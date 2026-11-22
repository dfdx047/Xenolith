add_library(xenia-gpu STATIC)
xe_platform_sources(xenia-gpu ${CMAKE_CURRENT_SOURCE_DIR})
target_include_directories(xenia-gpu PRIVATE
  ${PROJECT_SOURCE_DIR}/third_party/glslang
  ${PROJECT_SOURCE_DIR}/third_party/Vulkan-Headers/include
)
target_link_libraries(xenia-gpu PUBLIC fmt snappy xxhash xenia-base xenia-ui)
target_link_libraries(xenia-gpu PRIVATE glslang-spirv)
xe_target_defaults(xenia-gpu)

