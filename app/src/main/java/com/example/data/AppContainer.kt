package com.example.data

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.FolderWorkspaceService
import com.example.data.local.MediaStorageManager
import com.example.data.local.PreferencesRepository
import com.example.data.remote.GeminiApiClient
import com.example.data.remote.GestionSheetsClient
import com.example.data.remote.GoogleSheetsAuthManager
import com.example.data.remote.Http3RateClient
import com.example.data.repository.CatalogRepository
import com.example.data.security.GeminiVault
import com.example.data.zip.MuseZipGenerator
import com.example.data.zip.ZipCatalogService

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase by lazy { AppDatabase.create(appContext) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(appContext) }
    val mediaStorageManager: MediaStorageManager by lazy { MediaStorageManager(appContext) }
    val workspaceHistory by lazy { com.example.data.local.WorkspaceHistory(appContext, preferencesRepository) }
    val catalogRepository: CatalogRepository by lazy {
        CatalogRepository(database, database.catalogDao(), history = workspaceHistory)
    }
    val zipCatalogService: ZipCatalogService by lazy {
        ZipCatalogService(appContext, catalogRepository, mediaStorageManager)
    }
    val folderWorkspaceService: FolderWorkspaceService by lazy {
        FolderWorkspaceService(appContext, catalogRepository, mediaStorageManager)
    }
    val museZipGenerator: MuseZipGenerator by lazy {
        MuseZipGenerator(mediaStorageManager)
    }
    val geminiVault: GeminiVault by lazy { GeminiVault(appContext) }
    val geminiApiClient: GeminiApiClient by lazy { GeminiApiClient() }
    val googleSheetsAuthManager: GoogleSheetsAuthManager by lazy { GoogleSheetsAuthManager() }
    val gestionSheetsClient: GestionSheetsClient by lazy { GestionSheetsClient() }
    val http3RateClient: Http3RateClient by lazy { Http3RateClient(appContext) }
}
