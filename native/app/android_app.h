/*
 * xbased on Android: what the front end asks of the activity
 * (android/app/src/main/java/.../XbasedActivity.java).
 */
#ifndef NC_ANDROID_APP_H
#define NC_ANDROID_APP_H

#include <stdbool.h>

/* The app started again in a new process with these arguments (none: the
 * dashboard). Doesn't return. */
_Noreturn void nc_android_restart(int argc, const char *const *argv);
/* url into the file at to; false if it couldn't. Any thread. */
bool nc_android_fetch(const char *url, const char *to, int max_s, const char *accept);

#endif
