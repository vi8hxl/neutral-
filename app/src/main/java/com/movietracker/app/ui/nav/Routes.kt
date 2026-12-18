package com.movietracker.app.ui.nav

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val SIGNUP = "signup"
    const val SETUP = "setup"
    const val WATCHLIST = "watchlist"
    const val SEARCH = "search"
    const val SUGGESTIONS = "suggestions"
    const val PROFILE = "profile?uid={uid}"
    const val EDIT_PROFILE = "edit_profile"
    const val FOLLOW_LIST = "follows/{uid}/{type}"

    fun profile(uid: String? = null): String =
        if (uid == null) "profile" else "profile?uid=$uid"

    fun follows(uid: String, type: String): String = "follows/$uid/$type"
}
