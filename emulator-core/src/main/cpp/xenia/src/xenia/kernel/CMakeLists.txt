add_library(xenia-kernel STATIC)
xe_platform_sources(xenia-kernel ${CMAKE_CURRENT_SOURCE_DIR} RECURSIVE)
target_compile_definitions(xenia-kernel PRIVATE WITH_GZFILEOP)
target_link_libraries(xenia-kernel PUBLIC
  asio fmt mbedtls zlib-ng pugixml xenia-apu xenia-base xenia-cpu
  xenia-hid xenia-vfs
)
xe_target_defaults(xenia-kernel)
