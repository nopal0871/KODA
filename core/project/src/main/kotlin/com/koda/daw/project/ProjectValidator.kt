package com.koda.daw.project

import com.koda.daw.model.KodaProject

object ProjectValidator {
    fun validate(project: KodaProject): List<String> = buildList {
        if (project.name.isBlank()) add("Project name cannot be empty.")
        if (project.tempo <= 0.0) add("Tempo must be greater than zero.")
        if (project.numerator <= 0 || project.denominator <= 0) {
            add("Time signature is invalid.")
        }
    }
}
