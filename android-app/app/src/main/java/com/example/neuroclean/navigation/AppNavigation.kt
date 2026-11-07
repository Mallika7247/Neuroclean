package com.example.neuroclean.navigation

sealed class Screen(val route: String) {

    object Splash : Screen("splash")
    object Welcome : Screen("welcome")
    object Login : Screen("login")
    object Register : Screen("register")

    object Home : Screen("home")
    object Upload : Screen("upload")
    object Result : Screen("result")
    object History : Screen("history")
    object Profile : Screen("profile")
    object Notifications : Screen("notifications")
    object Feedback : Screen("feedback")
    object HelpCenter : Screen("helpcenter")
    object Settings : Screen("settings")
    object NearbySpecialists : Screen("nearby_specialists")
    object BookAppointment : Screen("book_appointment")
    object AppointmentHistory : Screen("appointment_history")
    object DoctorAppointments : Screen("doctor_appointments")
    object AppointmentDetails : Screen("appointment_details")

    object AdminDashboard : Screen("admin_dashboard")
}