package com.techfox.bananaprompt.ui.utils

import kotlinx.coroutines.android.awaitFrame as androidAwaitFrame

suspend fun awaitFrame() {
    androidAwaitFrame()
}
