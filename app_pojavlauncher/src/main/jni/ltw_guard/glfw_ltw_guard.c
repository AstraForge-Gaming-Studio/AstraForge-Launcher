#include "internal.h"
#include "ltw_compat_guard.h"

#include <dlfcn.h>
#include <mojoexec.h>

extern GLFWbool astraforgeOriginalInitEGL(void);

static GLFWglproc APIENTRY astraforge_egl_get_proc_hook(const char* procname) {
    return (GLFWglproc) astraforge_ltw_egl_get_proc_address(procname);
}

GLFWbool _glfwInitEGL(void) {
    if (!astraforgeOriginalInitEGL()) {
        return GLFW_FALSE;
    }
    if (astraforge_ltw_guard_is_active() && _glfw.egl.GetProcAddress != NULL) {
        void* handle = _glfw.egl.handle != NULL ? _glfw.egl.handle : mojoexec_acq_egl_handle();
        astraforge_ltw_guard_set_driver(handle, (astraforge_egl_get_proc_fn) _glfw.egl.GetProcAddress);
        _glfw.egl.GetProcAddress = astraforge_egl_get_proc_hook;
    }
    return GLFW_TRUE;
}
