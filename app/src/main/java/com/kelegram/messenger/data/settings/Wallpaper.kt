package com.kelegram.messenger.data.settings

import androidx.annotation.StringRes
import com.kelegram.messenger.R

/** Chat background styles available in Settings. */
enum class Wallpaper(@StringRes val labelRes: Int) {
    DOODLES(R.string.wallpaper_doodles),
    PLAIN(R.string.wallpaper_plain),
    GRADIENT(R.string.wallpaper_gradient),
}
