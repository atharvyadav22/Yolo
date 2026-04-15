package com.example.aiml.presentation.navigation

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.aiml.presentation.screens.ImgClassificationScreen
import com.example.aiml.presentation.screens.LayoutScreen
import com.example.aiml.presentation.screens.LiveObjectDetectionScreen
import com.example.aiml.utils.Routes



@Composable
fun AppNavHost(navController: NavHostController, modifier: PaddingValues) {

    NavHost(navController = navController, startDestination = Routes.Screens) {

       composable<Routes.Screens> {
           LayoutScreen(navController = navController, modifier = modifier)
       }

        composable<Routes.LiveImageClassification> {
            LiveObjectDetectionScreen(modifier)
        }

        composable<Routes.ImageClassification>{
            ImgClassificationScreen(modifier)
        }


    }
}

