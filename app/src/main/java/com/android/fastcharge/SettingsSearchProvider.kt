/*
 * SPDX-FileCopyrightText: 2026 Mutlu
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.fastcharge

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri

/**
 * Makes the app findable in Settings search. This is what SearchIndexablesProvider does; that
 * class isn't in the public SDK, and the APK for the KernelSU module is built with Gradle.
 */
class SettingsSearchProvider : ContentProvider() {
    override fun onCreate() = true

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?,
    ): Cursor? = when (uri.lastPathSegment) {
        "indexables_raw" -> raw()
        "indexables_xml_res" -> MatrixCursor(XML_RES_COLUMNS)
        "non_indexables_key" -> MatrixCursor(arrayOf("key_value"))
        else -> null
    }

    private fun raw(): Cursor {
        val context = context!!
        val values = mapOf<String, Any>(
            "rank" to 1,
            "title" to context.getString(R.string.fast_charge_title),
            "summaryOn" to context.getString(R.string.fast_charge_summary),
            "summaryOff" to context.getString(R.string.fast_charge_summary),
            "keywords" to context.getString(R.string.search_keywords),
            "screenTitle" to context.getString(R.string.fast_charge_title),
            "iconResId" to 0,
            "intentAction" to "com.android.settings.action.IA_SETTINGS",
            "intentTargetPackage" to context.packageName,
            "intentTargetClass" to FastChargeActivity::class.java.name,
            "key" to "fastcharge",
            "user_id" to -1,
        )
        return MatrixCursor(RAW_COLUMNS).apply {
            addRow(RAW_COLUMNS.map { values[it] }.toTypedArray())
        }
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<String>?,
    ) = 0

    private companion object {
        // The order matters: Settings reads the columns by index (SearchIndexablesContract)
        val RAW_COLUMNS = arrayOf(
            "rank", "title", "summaryOn", "summaryOff", "entries", "keywords", "screenTitle",
            "className", "iconResId", "intentAction", "intentTargetPackage",
            "intentTargetClass", "key", "user_id", "payload_type", "payload",
        )
        val XML_RES_COLUMNS = arrayOf(
            "rank", "xmlResId", "className", "iconResId", "intentAction",
            "intentTargetPackage", "intentTargetClass",
        )
    }
}
