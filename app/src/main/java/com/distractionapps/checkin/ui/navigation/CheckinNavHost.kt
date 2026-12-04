package com.distractionapps.checkin.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.distractionapps.checkin.ui.analytics.AnalisisScreen
import com.distractionapps.checkin.ui.analytics.AnalisisViewModel
import com.distractionapps.checkin.ui.checkins.CheckinScreen
import com.distractionapps.checkin.ui.home.HomeScreen
import com.distractionapps.checkin.ui.notes.DayNoteScreen
import com.distractionapps.checkin.ui.projects.ProjectBoardScreen
import com.distractionapps.checkin.ui.projects.ProjectsCalendarScreen
import com.distractionapps.checkin.ui.routines.RutinasScreen
import com.distractionapps.checkin.ui.rules.ReglasScreen
import com.distractionapps.checkin.ui.social.SocialContactScreen
import com.distractionapps.checkin.ui.social.SocialListScreen
import com.distractionapps.checkin.ui.timers.NuevaAlarmaScreen
import com.distractionapps.checkin.ui.timers.TemporizadoresScreen
import com.distractionapps.checkin.domain.time.dateKey

@Composable
fun CheckinNavHost() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenRoutine = { id -> navController.navigate(Routes.rutinas(id)) },
                onOpenRuleSheet = { id -> navController.navigate(Routes.reglas(id)) },
                onOpenCheckin = { navController.navigate(Routes.CHECKIN_QUICK) },
                onOpenAnalisis = { navController.navigate(Routes.ANALISIS) },
                onOpenNota = { navController.navigate(Routes.NOTA_HOY) },
                onOpenTemporizadores = { tab -> navController.navigate(Routes.temporizadores(tab)) },
                onOpenProject = { id -> navController.navigate(Routes.proyecto(id)) },
                onOpenSocial = { navController.navigate(Routes.SOCIAL) },
                onOpenCalendario = { navController.navigate(Routes.CALENDARIO) },
            )
        }

        composable(Routes.CALENDARIO) {
            ProjectsCalendarScreen(
                onBack = { navController.popBackStack() },
                onOpenProject = { id -> navController.navigate(Routes.proyecto(id)) },
            )
        }

        composable(Routes.NOTA_HOY) {
            DayNoteScreen(
                initialDate = dateKey(),
                screenTitle = "Nota del día",
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            Routes.RUTINAS,
            arguments = listOf(navArgument("routineId") { type = NavType.StringType; nullable = true; defaultValue = null }),
        ) { backStackEntry ->
            RutinasScreen(
                initialRoutineId = backStackEntry.arguments?.getString("routineId"),
                onBack = { navController.popBackStack() },
                onOpenAlarma = { alarmId, routineId -> navController.navigate(Routes.nuevaAlarma(id = alarmId, routineId = routineId)) },
            )
        }

        composable(
            Routes.REGLAS,
            arguments = listOf(navArgument("sheetId") { type = NavType.StringType; nullable = true; defaultValue = null }),
        ) { backStackEntry ->
            ReglasScreen(
                initialSheetId = backStackEntry.arguments?.getString("sheetId"),
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.CHECKIN_QUICK) {
            CheckinScreen(
                onBack = { navController.popBackStack() },
                onOpenAnalisis = { navController.navigate(Routes.ANALISIS) },
            )
        }

        composable(Routes.ANALISIS) { backStackEntry ->
            // Se escopea al back stack entry de Hoy (no al de esta ruta) para que
            // los datos ya cargados sobrevivan al salir y volver a entrar — si no,
            // cada visita recrea el ViewModel desde cero y se ve el "pop" de carga
            // (primero vacío, luego el calendario) cada vez, no solo la primera.
            val homeEntry = remember(backStackEntry) { navController.getBackStackEntry(Routes.HOME) }
            val viewModel: AnalisisViewModel = hiltViewModel(homeEntry)
            AnalisisScreen(onBack = { navController.popBackStack() }, viewModel = viewModel)
        }

        composable(
            Routes.TEMPORIZADORES,
            arguments = listOf(navArgument("tab") { type = NavType.StringType; nullable = true; defaultValue = null }),
        ) { backStackEntry ->
            TemporizadoresScreen(
                initialTab = backStackEntry.arguments?.getString("tab"),
                onBack = { navController.popBackStack() },
                onOpenAlarma = { id -> navController.navigate(Routes.nuevaAlarma(id = id)) },
            )
        }

        composable(
            Routes.PROYECTO,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType; nullable = true; defaultValue = null }),
        ) { backStackEntry ->
            ProjectBoardScreen(
                projectId = backStackEntry.arguments?.getString("projectId"),
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.SOCIAL) {
            SocialListScreen(
                onBack = { navController.popBackStack() },
                onOpenContact = { id -> navController.navigate(Routes.socialContacto(id)) },
            )
        }

        composable(
            Routes.SOCIAL_CONTACTO,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { backStackEntry ->
            SocialContactScreen(
                contactId = backStackEntry.arguments?.getString("id") ?: "",
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            Routes.NUEVA_ALARMA,
            arguments = listOf(
                navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("routineId") { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
        ) { backStackEntry ->
            NuevaAlarmaScreen(
                alarmId = backStackEntry.arguments?.getString("id"),
                presetRoutineId = backStackEntry.arguments?.getString("routineId"),
                onBack = { navController.popBackStack() },
            )
        }
    }
}
