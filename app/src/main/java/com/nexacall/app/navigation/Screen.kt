package com.nexacall.app.navigation

/**
 * Navigation routes for NexaCall.
 */
sealed class Screen(val route: String) {
    data object Auth : Screen("auth")
    data object SignIn : Screen("sign_in")
    data object SignUp : Screen("sign_up")
    data object CallLog : Screen("call_log")
    data object Contacts : Screen("contacts")
    data object OutgoingCall : Screen("outgoing_call/{calleeId}/{calleeName}") {
        fun createRoute(calleeId: String, calleeName: String) =
            "outgoing_call/$calleeId/$calleeName"
    }
    data object IncomingCall : Screen("incoming_call/{callerId}/{callerName}/{callId}") {
        fun createRoute(callerId: String, callerName: String, callId: String) =
            "incoming_call/$callerId/$callerName/$callId"
    }
    data object ActiveCall : Screen("active_call")
    data object Profile : Screen("profile")
}
