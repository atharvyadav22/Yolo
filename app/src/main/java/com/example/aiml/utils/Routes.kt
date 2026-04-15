package com.example.aiml.utils

import kotlinx.serialization.Serializable

sealed class Routes(){

    @Serializable
    data object Screens : Routes()


    @Serializable
    data object ImageClassification: Routes()

    @Serializable
    data object LiveImageClassification: Routes()
}
