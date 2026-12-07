#ifndef XENIA_GPU_SMART_FRAME_PACER_H_
#define XENIA_GPU_SMART_FRAME_PACER_H_

#include <cstdint>

namespace xe::gpu {

// Pure-logic presentation pacer for "Smart 30 FPS lock without slowdown":
// keeps the guest clock, vblank cadence, and XMA audio at 100% speed while
// capping host swapchain presentation to 30 Hz via presentation skip.
class SmartFramePacer {
 public:
  static constexpr uint64_t kTargetPeriodNs = 33333333ULL;
  // 2 ms jitter tolerance (~31.33 ms threshold) so native 30 FPS games never
  // accidentally skip a frame due to normal scheduling jitter.
  static constexpr uint64_t kJitterToleranceNs = 2000000ULL;

  struct Decision {
    bool present;
    uint64_t presented_total;
    uint64_t skipped_total;
  };

  Decision Evaluate(uint64_t now_ns, bool enabled) {
    if (!enabled) {
      last_presented_ns_ = 0;
      return {true, ++presented_count_, skipped_count_};
    }
    if (last_presented_ns_ == 0 || now_ns < last_presented_ns_) {
      last_presented_ns_ = now_ns;
      return {true, ++presented_count_, skipped_count_};
    }
    const uint64_t elapsed = now_ns - last_presented_ns_;
    if (elapsed >= (kTargetPeriodNs - kJitterToleranceNs)) {
      // Preserve phase across minor scheduling jitter (< ~41 ms), but rebase on
      // genuinely slow GPU frames so a fast follow-up frame isn't double-presented.
      if (elapsed >= kTargetPeriodNs + 8000000ULL) {
        last_presented_ns_ = now_ns;
      } else {
        last_presented_ns_ += kTargetPeriodNs;
        if (last_presented_ns_ > now_ns) {
          last_presented_ns_ = now_ns;
        }
      }
      return {true, ++presented_count_, skipped_count_};
    }
    return {false, presented_count_, ++skipped_count_};
  }

  void Reset() {
    last_presented_ns_ = 0;
    presented_count_ = 0;
    skipped_count_ = 0;
  }

 private:
  uint64_t last_presented_ns_ = 0;
  uint64_t presented_count_ = 0;
  uint64_t skipped_count_ = 0;
};

}  // namespace xe::gpu

#endif  // XENIA_GPU_SMART_FRAME_PACER_H_
