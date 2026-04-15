package com.example.aiml.presentation.components

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import com.example.aiml.utils.Routes

@Composable
fun ButtonComponent(navController: NavController, name: String, routes: Routes){

    Button(onClick = {

        navController.navigate(routes)
    }) {
        Text("$name Model")
    }

}

