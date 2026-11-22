/**
 ******************************************************************************
 * Xenia : Xbox 360 Emulator Research Project                                 *
 ******************************************************************************
 * Copyright 2022 Ben Vanik. All rights reserved.                             *
 * Released under the BSD license - see LICENSE in the root for more details. *
 ******************************************************************************
 */

#include "xenia/base/exception_handler.h"

#include <signal.h>
#include <unistd.h>
#include <atomic>
#include <cstdint>
#include <cstdio>

#include "xenia/base/assert.h"
#include "xenia/base/host_thread_context.h"
#include "xenia/base/logging.h"
#include "xenia/base/math.h"
#include "xenia/base/platform.h"
#include "xenia/base/threading.h"

namespace xe {

bool signal_handlers_installed_ = false;
struct sigaction original_sigill_handler_;
struct sigaction original_sigsegv_handler_;
struct sigaction original_sigbus_handler_;

// This can be as large as needed, but isn't often needed.
// As we will be sometimes firing many exceptions we want to avoid having to
// scan the table too much or invoke many custom handlers.
constexpr size_t kMaxHandlerCount = 8;

// All custom handlers, left-aligned and null terminated.
// Executed in order.
std::pair<ExceptionHandler::Handler, void*> handlers_[kMaxHandlerCount];

// Told about a fault no handler resolved, before the previous handler runs.
static std::atomic<ExceptionHandler::UnhandledFaultHook> unhandled_fault_hook_{
    nullptr};

// Zero-copy fast path for watched-memory Data Aborts on ARM64 Linux/Android.
static void* fast_av_data_ = nullptr;
static std::atomic<ExceptionHandler::FastAccessViolationHandler> fast_av_fn_{
    nullptr};

static void ExceptionHandlerCallback(int signal_number, siginfo_t* signal_info,
                                     void* signal_context) {
  if (signal_number == SIGSEGV &&
      xe::threading::Fiber::IsStackOverflowFault(signal_info->si_addr)) {
    // Crash-safe diagnostic, the process is going down on the default action.
    char buf[96];
    int n =
        std::snprintf(buf, sizeof(buf), "Fiber stack overflow: fault at %p\n",
                      signal_info->si_addr);
    if (n > 0) {
      (void)::write(STDERR_FILENO, buf, static_cast<size_t>(n));
    }
    XELOGE("Fiber stack overflow: fault at {:X}",
           reinterpret_cast<uintptr_t>(signal_info->si_addr));
  }

#if XE_ARCH_ARM64 && !XE_PLATFORM_MAC
  // Zero-copy SIGSEGV/SIGBUS fast path: inspect ucontext_t.__reserved for
  // esr_context (ESR_MAGIC = 0x45535201) directly and resolve watched-memory
  // Data Aborts without copying GPRs or 2x512 B of NEON fpsimd_context.
  if ((signal_number == SIGSEGV || signal_number == SIGBUS) && signal_info) {
    if (ExceptionHandler::FastAccessViolationHandler fast_fn =
            fast_av_fn_.load(std::memory_order_acquire)) {
      const mcontext_t& fast_mc =
          reinterpret_cast<const ucontext_t*>(signal_context)->uc_mcontext;
      const uint8_t* const reserved_base =
          reinterpret_cast<const uint8_t*>(fast_mc.__reserved);
      constexpr size_t kReservedSize = sizeof(fast_mc.__reserved);
      size_t offset = 0;
      while (offset + sizeof(struct _aarch64_ctx) <= kReservedSize) {
        const auto* ext = reinterpret_cast<const struct _aarch64_ctx*>(
            reserved_base + offset);
        if (!ext->magic || ext->size < sizeof(struct _aarch64_ctx) ||
            (ext->size & 3) != 0 || offset + ext->size > kReservedSize) {
          break;
        }
        if (ext->magic == ESR_MAGIC &&
            ext->size >= sizeof(struct esr_context)) {
          const uint64_t esr =
              reinterpret_cast<const struct esr_context*>(ext)->esr;
          // Data Abort EC: 0b100100 (lower EL) or 0b100101 (same EL).
          if (((esr >> 26) & 0b111110) == 0b100100) {
            constexpr uint64_t kEsrWnR = UINT64_C(1) << 6;
            constexpr uint64_t kEsrCm = UINT64_C(1) << 8;
            const bool is_write = (esr & (kEsrWnR | kEsrCm)) == kEsrWnR;
            if (fast_fn(fast_av_data_, uint64_t(fast_mc.pc),
                        reinterpret_cast<uint64_t>(signal_info->si_addr),
                        is_write)) {
              return;
            }
          }
          break;
        }
        offset += ext->size;
      }
    }
  }
#endif  // XE_ARCH_ARM64 && !XE_PLATFORM_MAC
  mcontext_t& mcontext =
      reinterpret_cast<ucontext_t*>(signal_context)->uc_mcontext;

  HostThreadContext thread_context;

#if XE_ARCH_ARM64
  // Linux: mcontext is a struct with direct member access.
  std::memcpy(thread_context.x, mcontext.regs, sizeof(thread_context.x));
  thread_context.sp = mcontext.sp;
  thread_context.pc = mcontext.pc;
  thread_context.pstate = mcontext.pstate;
  struct fpsimd_context* mcontext_fpsimd = nullptr;
  struct esr_context* mcontext_esr = nullptr;
  for (struct _aarch64_ctx* mcontext_extension =
           reinterpret_cast<struct _aarch64_ctx*>(mcontext.__reserved);
       mcontext_extension->magic;
       mcontext_extension = reinterpret_cast<struct _aarch64_ctx*>(
           reinterpret_cast<uint8_t*>(mcontext_extension) +
           mcontext_extension->size)) {
    switch (mcontext_extension->magic) {
      case FPSIMD_MAGIC:
        mcontext_fpsimd =
            reinterpret_cast<struct fpsimd_context*>(mcontext_extension);
        break;
      case ESR_MAGIC:
        mcontext_esr =
            reinterpret_cast<struct esr_context*>(mcontext_extension);
        break;
      default:
        break;
    }
  }
  assert_not_null(mcontext_fpsimd);
  if (mcontext_fpsimd) {
    thread_context.fpsr = mcontext_fpsimd->fpsr;
    thread_context.fpcr = mcontext_fpsimd->fpcr;
    std::memcpy(thread_context.v, mcontext_fpsimd->vregs,
                sizeof(thread_context.v));
  }
#endif  // XE_ARCH

  Exception ex;
  switch (signal_number) {
    case SIGILL:
      ex.InitializeIllegalInstruction(&thread_context);
      break;
    case SIGBUS:
    case SIGSEGV: {
      Exception::AccessViolationOperation access_violation_operation;
#if XE_ARCH_ARM64
      // For a Data Abort (EC - ESR_EL1 bits 31:26 - 0b100100 from a lower
      // Exception Level, 0b100101 without a change in the Exception Level),
      // bit 6 is 0 for reading from a memory location, 1 for writing to a
      // memory location. Bit 8 marks cache maintenance, which sets bit 6 but
      // needs only read access. DC ZVA leaves bit 8 clear.
      if (mcontext_esr && ((mcontext_esr->esr >> 26) & 0b111110) == 0b100100) {
        constexpr uint64_t kEsrWnR = UINT64_C(1) << 6;
        constexpr uint64_t kEsrCm = UINT64_C(1) << 8;
        access_violation_operation =
            (mcontext_esr->esr & (kEsrWnR | kEsrCm)) == kEsrWnR
                ? Exception::AccessViolationOperation::kWrite
                : Exception::AccessViolationOperation::kRead;
      } else if (mcontext.pc ==
                 reinterpret_cast<uint64_t>(signal_info->si_addr)) {
        // A jump to an unmapped address faults on the fetch, with no
        // instruction to read.
        access_violation_operation =
            Exception::AccessViolationOperation::kUnknown;
      } else {
        // Determine the memory access direction based on which instruction has
        // requested it.
        // esr_context may be unavailable on certain hosts (for instance, on
        // Android, it was added only in NDK r16 - which is the first NDK
        // version to support the Android API level 27, while NDK r15 doesn't
        // have esr_context in its API 26 sigcontext.h).
        // On AArch64 (unlike on AArch32), the program counter is the address of
        // the currently executing instruction.
        bool instruction_is_store;
        if (IsArm64LoadPrefetchStore(
                *reinterpret_cast<const uint32_t*>(mcontext.pc),
                instruction_is_store)) {
          access_violation_operation =
              instruction_is_store ? Exception::AccessViolationOperation::kWrite
                                   : Exception::AccessViolationOperation::kRead;
        } else {
          assert_always(
              "No ESR in the exception thread context, or it's not a Data "
              "Abort, and the faulting instruction is not a known load, "
              "prefetch or store instruction");
          access_violation_operation =
              Exception::AccessViolationOperation::kUnknown;
        }
      }
#else
      access_violation_operation =
          Exception::AccessViolationOperation::kUnknown;
#endif  // XE_ARCH
      ex.InitializeAccessViolation(
          &thread_context, reinterpret_cast<uint64_t>(signal_info->si_addr),
          access_violation_operation);
    } break;
    default:
      assert_unhandled_case(signal_number);
  }

  for (size_t i = 0; i < xe::countof(handlers_) && handlers_[i].first; ++i) {
    if (handlers_[i].first(&ex, handlers_[i].second)) {
      // Exception handled.
#if XE_ARCH_ARM64
      uint32_t modified_register_index;
      uint32_t modified_x_registers_remaining = ex.modified_x_registers();
      while (xe::bit_scan_forward(modified_x_registers_remaining,
                                  &modified_register_index)) {
        modified_x_registers_remaining &=
            ~(UINT32_C(1) << modified_register_index);
        mcontext.regs[modified_register_index] =
            thread_context.x[modified_register_index];
      }
      mcontext.sp = thread_context.sp;
      mcontext.pc = thread_context.pc;
      mcontext.pstate = thread_context.pstate;
      if (mcontext_fpsimd) {
        mcontext_fpsimd->fpsr = thread_context.fpsr;
        mcontext_fpsimd->fpcr = thread_context.fpcr;
        uint32_t modified_v_registers_remaining = ex.modified_v_registers();
        while (xe::bit_scan_forward(modified_v_registers_remaining,
                                    &modified_register_index)) {
          modified_v_registers_remaining &=
              ~(UINT32_C(1) << modified_register_index);
          std::memcpy(&mcontext_fpsimd->vregs[modified_register_index],
                      &thread_context.v[modified_register_index],
                      sizeof(vec128_t));
        }
      }
#endif  // XE_ARCH
      return;
    }
  }

  // No registered handler resolved this fault. Chain to the handler that was
  // installed before us (on Android this is the platform / debuggerd handler)
  // so the process crashes with a tombstone. Without this, returning here lets
  // the kernel re-execute the faulting instruction, which faults again
  // immediately -> an infinite fault->handler->return loop that pegs the thread
  // at 100% CPU and looks like a hang / black screen instead of a crash.
  if (ExceptionHandler::UnhandledFaultHook hook =
          unhandled_fault_hook_.load(std::memory_order_acquire)) {
#if XE_ARCH_ARM64
    const uintptr_t pc = uintptr_t(thread_context.pc);
#else
    const uintptr_t pc = 0;
#endif
    hook(signal_number, signal_info ? signal_info->si_code : 0,
         reinterpret_cast<uintptr_t>(signal_info ? signal_info->si_addr
                                                 : nullptr),
         pc);
  }
  const struct sigaction* previous_handler = nullptr;
  switch (signal_number) {
    case SIGSEGV:
      previous_handler = &original_sigsegv_handler_;
      break;
    case SIGBUS:
      previous_handler = &original_sigbus_handler_;
      break;
    case SIGILL:
      previous_handler = &original_sigill_handler_;
      break;
  }
  if (previous_handler) {
    if ((previous_handler->sa_flags & SA_SIGINFO) &&
        previous_handler->sa_sigaction) {
      previous_handler->sa_sigaction(signal_number, signal_info,
                                     signal_context);
      return;
    }
    if (!(previous_handler->sa_flags & SA_SIGINFO) &&
        previous_handler->sa_handler &&
        previous_handler->sa_handler != SIG_DFL &&
        previous_handler->sa_handler != SIG_IGN) {
      previous_handler->sa_handler(signal_number);
      return;
    }
  }
  // No usable previous handler: restore the default action so the re-executed
  // faulting instruction terminates the process at the real fault site,
  // producing an accurate tombstone.
  signal(signal_number, SIG_DFL);
}

void ExceptionHandler::SetFastAccessViolationHandler(
    FastAccessViolationHandler fn, void* data) {
  if (fn) {
    fast_av_data_ = data;
    fast_av_fn_.store(fn, std::memory_order_release);
  } else {
    fast_av_fn_.store(nullptr, std::memory_order_release);
    fast_av_data_ = nullptr;
  }
}

void ExceptionHandler::SetUnhandledFaultHook(UnhandledFaultHook hook) {
  unhandled_fault_hook_.store(hook, std::memory_order_release);
}

void ExceptionHandler::Install(Handler fn, void* data) {
  if (!signal_handlers_installed_) {
    struct sigaction signal_handler;

    std::memset(&signal_handler, 0, sizeof(signal_handler));
    signal_handler.sa_sigaction = ExceptionHandlerCallback;
    // SA_ONSTACK: an exhausted fiber stack cannot host the handler frame, run
    // on the per-thread sigaltstack instead.
    // SA_NODEFER: the handler faults on guest memory it protects itself, and a
    // nested fault is undeliverable while the kernel blocks the signal - it
    // retries forever on macOS, kills the process on Linux. Re-entry is safe:
    // the handler only touches the context it is given, and the global critical
    // region is recursive.
    signal_handler.sa_flags = SA_SIGINFO | SA_ONSTACK | SA_NODEFER;

    if (sigaction(SIGILL, &signal_handler, &original_sigill_handler_) != 0) {
      assert_always("Failed to install new SIGILL handler");
    }
    if (sigaction(SIGSEGV, &signal_handler, &original_sigsegv_handler_) != 0) {
      assert_always("Failed to install new SIGSEGV handler");
    }
    if (sigaction(SIGBUS, &signal_handler, &original_sigbus_handler_) != 0) {
      assert_always("Failed to install new SIGBUS handler");
    }
    signal_handlers_installed_ = true;
  }

  for (size_t i = 0; i < xe::countof(handlers_); ++i) {
    if (!handlers_[i].first) {
      handlers_[i].first = fn;
      handlers_[i].second = data;
      return;
    }
  }
  assert_always("Too many exception handlers installed");
}

void ExceptionHandler::Uninstall(Handler fn, void* data) {
  for (size_t i = 0; i < xe::countof(handlers_); ++i) {
    if (handlers_[i].first == fn && handlers_[i].second == data) {
      for (; i < xe::countof(handlers_) - 1; ++i) {
        handlers_[i] = handlers_[i + 1];
      }
      handlers_[i].first = nullptr;
      handlers_[i].second = nullptr;
      break;
    }
  }

  bool has_any = false;
  for (size_t i = 0; i < xe::countof(handlers_); ++i) {
    if (handlers_[i].first) {
      has_any = true;
      break;
    }
  }
  if (!has_any) {
    if (signal_handlers_installed_) {
      if (sigaction(SIGILL, &original_sigill_handler_, NULL) != 0) {
        assert_always("Failed to restore original SIGILL handler");
      }
      if (sigaction(SIGSEGV, &original_sigsegv_handler_, NULL) != 0) {
        assert_always("Failed to restore original SIGSEGV handler");
      }
      if (sigaction(SIGBUS, &original_sigbus_handler_, NULL) != 0) {
        assert_always("Failed to restore original SIGBUS handler");
      }
      signal_handlers_installed_ = false;
    }
  }
}

}  // namespace xe
