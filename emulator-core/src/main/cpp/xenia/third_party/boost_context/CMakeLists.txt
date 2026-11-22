# boost_context: Boost.Context fcontext_t fiber primitives (BSL-1.0).
#
# Builds make_/jump_/ontop_fcontext straight out of the boostorg/context
# submodule (./context). We consume only these three asm primitives; the
# extern "C" declarations and the guarded-stack allocator live in
# src/xenia/base/threading_fiber.cc, so no Boost headers are pulled in and the
# submodule stays pristine.

set(_bc_asm_dir "${CMAKE_CURRENT_SOURCE_DIR}/context/src/asm")
if(NOT EXISTS "${_bc_asm_dir}")
  message(FATAL_ERROR
    "boostorg/context submodule missing at ${_bc_asm_dir}. "
    "Run: git submodule update --init third_party/boost_context/context")
endif()

# None of the project's global C/C++ compile options are needed to assemble
# fcontext, so drop the inherited options for this directory.
set_directory_properties(PROPERTIES COMPILE_OPTIONS "")

# AArch64 ELF (Android) is the only target.
set(_bc_variant "arm64_aapcs_elf_gas.S")
enable_language(ASM)

add_library(boost_context STATIC
  "${_bc_asm_dir}/make_${_bc_variant}"
  "${_bc_asm_dir}/jump_${_bc_variant}"
  "${_bc_asm_dir}/ontop_${_bc_variant}"
)

# Boost's sources tag the routines with BOOST_CONTEXT_EXPORT; for a static lib
# it must be empty.
target_compile_definitions(boost_context PRIVATE "BOOST_CONTEXT_EXPORT=")

