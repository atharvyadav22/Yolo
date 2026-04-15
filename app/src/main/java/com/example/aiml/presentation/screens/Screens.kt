package com.example.aiml.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import com.example.aiml.presentation.components.ButtonComponent
import com.example.aiml.utils.Routes

@Composable
fun LayoutScreen(navController: NavController, modifier: PaddingValues) {

    Column(
        modifier = Modifier
            .padding(modifier)
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {

        ButtonComponent(navController, "Realtime Classification", Routes.LiveImageClassification)

        ButtonComponent(navController, "Img Classification", Routes.ImageClassification)

    }
}
