add_library(xenia-ui-vulkan STATIC)
xe_platform_sources(xenia-ui-vulkan ${CMAKE_CURRENT_SOURCE_DIR})
xe_platform_sources(xenia-ui-vulkan ${CMAKE_CURRENT_SOURCE_DIR}/functions)
target_sources(xenia-ui-vulkan PRIVATE
  ${PROJECT_SOURCE_DIR}/../zerofg/integration/xenia/zerofg_xenia_adapter.cc
)
target_include_directories(xenia-ui-vulkan PRIVATE ${PROJECT_SOURCE_DIR}/..)
target_link_libraries(xenia-ui-vulkan PRIVATE zerofg::zerofg)
# Shader bytecode is committed (see gpu/vulkan/CMakeLists.txt).
target_include_directories(xenia-ui-vulkan PRIVATE
  ${PROJECT_SOURCE_DIR}/third_party/Vulkan-Headers/include
  ${PROJECT_SOURCE_DIR}/third_party/glslang
)
target_link_libraries(xenia-ui-vulkan PUBLIC xenia-base xenia-ui)
if(APPLE)
  target_link_libraries(xenia-ui-vulkan PUBLIC MoltenVK)
endif()
xe_target_defaults(xenia-ui-vulkan)

