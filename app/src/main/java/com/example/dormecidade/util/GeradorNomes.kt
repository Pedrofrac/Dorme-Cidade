package com.example.dormecidade.util

object GeradorNomes {
    private val nomes = listOf(
        "Cobra", "Tigre", "Pantera", "Gavião", "Coruja",
        "Rato", "Lobo", "Raposa", "Urso", "Pinguim"
    )

    fun gerarAleatorio(): String {
        return nomes.random()
    }
}
