package com.koda.daw.storage

import com.koda.daw.model.KodaProject

interface ProjectStore {
    suspend fun save(project: KodaProject)
    suspend fun load(projectId: String): KodaProject?
    suspend fun list(): List<KodaProject>
    suspend fun delete(projectId: String)
}
