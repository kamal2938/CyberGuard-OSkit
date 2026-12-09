package com.example.domain

import com.example.data.FinanceTransactionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class GoogleSheetSyncResult(
    val success: Boolean,
    val message: String,
    val syncedCount: Int = 0,
    val pulledTransactions: List<FinanceTransactionEntity> = emptyList()
)

object GoogleSheetDatabaseClient {

    /**
     * Ready-to-paste Google Apps Script code for the user's Google Sheet
     * (Extensions -> Apps Script -> Deploy as Web App -> Anyone).
     * Handles Google Sheet Date auto-conversion safely using formatDateCell() and getDisplayValues().
     */
    const val APPS_SCRIPT_CODE: String = """function getFinanceSheet() {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = ss.getSheetByName("SmartFinance");
  if (!sheet) {
    var first = ss.getSheets()[0];
    if (first && first.getName() !== "DeviceControl" && first.getName() !== "ControlMeta") {
      sheet = first;
    } else {
      sheet = ss.insertSheet("SmartFinance");
    }
  }
  if (sheet.getLastRow() === 0) {
    sheet.appendRow(["ID", "Date", "Month", "Type", "Category", "Amount", "PaymentMethod", "Note", "CreatedAt", "UpdatedAt"]);
    sheet.getRange(1, 1, 1, 10).setFontWeight("bold");
  }
  return sheet;
}

function getDeviceControlSheet() {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = ss.getSheetByName("DeviceControl");
  if (!sheet) {
    sheet = ss.insertSheet("DeviceControl");
  }
  if (sheet.getLastRow() === 0) {
    sheet.appendRow([
      "DeviceID", "AliasName", "BrandModel", "AndroidVersion",
      "AppVersionName", "AppVersionCode", "Role", "LastSeen",
      "HealthScore", "RamUsagePct", "StorageUsagePct", "BatteryPct",
      "Workstation", "Modules", "Reports", "BotAPI",
      "TelegramBot", "SmartFinance", "VoiceChanger", "IsPaused"
    ]);
    sheet.getRange(1, 1, 1, 20).setFontWeight("bold");
  }
  return sheet;
}

function getControlMetaSheet() {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = ss.getSheetByName("ControlMeta");
  if (!sheet) {
    sheet = ss.insertSheet("ControlMeta");
  }
  if (sheet.getLastRow() === 0) {
    sheet.appendRow(["Key", "Value", "UpdatedAt"]);
    sheet.getRange(1, 1, 1, 3).setFontWeight("bold");
  }
  return sheet;
}

function readMetaMap() {
  var sheet = getControlMetaSheet();
  var map = {};
  var lastRow = sheet.getLastRow();
  if (lastRow > 1) {
    var vals = sheet.getRange(2, 1, lastRow - 1, 2).getDisplayValues();
    for (var i = 0; i < vals.length; i++) {
      var k = String(vals[i][0] || "").trim();
      if (k) {
        map[k] = String(vals[i][1] || "");
      }
    }
  }
  return map;
}

function writeMetaKey(key, value) {
  var sheet = getControlMetaSheet();
  var lastRow = sheet.getLastRow();
  var foundRow = -1;
  if (lastRow > 1) {
    var keys = sheet.getRange(2, 1, lastRow - 1, 1).getDisplayValues();
    for (var i = 0; i < keys.length; i++) {
      if (String(keys[i][0]).trim() === String(key)) {
        foundRow = i + 2;
        break;
      }
    }
  }
  var nowIso = new Date().toISOString();
  var rowVals = [String(key), String(value === undefined || value === null ? "" : value), nowIso];
  if (foundRow > 0) {
    sheet.getRange(foundRow, 1, 1, 3).setValues([rowVals]);
  } else {
    sheet.appendRow(rowVals);
  }
}

function parseBoolCell(val, fallbackVal) {
  if (val === true || val === false) return val;
  var s = String(val === undefined || val === null ? "" : val).trim().toLowerCase();
  if (s === "true" || s === "1" || s === "yes") return true;
  if (s === "false" || s === "0" || s === "no") return false;
  return fallbackVal;
}

function safeNumCell(val, fallbackVal) {
  if (val === undefined || val === null || val === "") return fallbackVal;
  var n = Number(val);
  return isNaN(n) ? fallbackVal : n;
}

function rowToDeviceObj(r) {
  return {
    deviceId: String(r[0] || "").trim(),
    aliasName: String(r[1] || "").trim(),
    brandModel: String(r[2] || "").trim(),
    androidVersion: String(r[3] || "").trim(),
    appVersionName: String(r[4] || "1.0").trim(),
    appVersionCode: safeNumCell(r[5], 1),
    role: String(r[6] || "CHILD").trim(),
    lastSeen: String(r[7] || "").trim(),
    healthScore: safeNumCell(r[8], 100),
    ramUsagePct: safeNumCell(r[9], 0),
    storageUsagePct: safeNumCell(r[10], 0),
    batteryPct: safeNumCell(r[11], 0),
    policy: {
      workstation: parseBoolCell(r[12], true),
      modules: parseBoolCell(r[13], true),
      reports: parseBoolCell(r[14], true),
      botApi: parseBoolCell(r[15], true),
      telegramBot: parseBoolCell(r[16], false),
      smartFinance: parseBoolCell(r[17], false),
      voiceChanger: parseBoolCell(r[18], false),
      isPaused: parseBoolCell(r[19], false)
    }
  };
}

function findDeviceRowIndex(sheet, deviceId) {
  var lastRow = sheet.getLastRow();
  if (lastRow <= 1) return -1;
  var ids = sheet.getRange(2, 1, lastRow - 1, 1).getDisplayValues();
  for (var i = 0; i < ids.length; i++) {
    if (String(ids[i][0]).trim() === String(deviceId).trim()) {
      return i + 2;
    }
  }
  return -1;
}

function readAllDevices() {
  var sheet = getDeviceControlSheet();
  var lastRow = sheet.getLastRow();
  var devices = [];
  if (lastRow > 1) {
    var vals = sheet.getRange(2, 1, lastRow - 1, 20).getDisplayValues();
    for (var i = 0; i < vals.length; i++) {
      if (String(vals[i][0] || "").trim()) {
        devices.push(rowToDeviceObj(vals[i]));
      }
    }
  }
  return devices;
}

var SCRIPT_VERSION = 2;

function migrateLegacyChildRowsIfNeeded(dcSheet, meta) {
  if (String(meta["migrated_v2_defaults"] || "") === "true") {
    return;
  }
  var lastRow = dcSheet.getLastRow();
  if (lastRow > 1) {
    var vals = dcSheet.getRange(2, 1, lastRow - 1, 20).getDisplayValues();
    for (var i = 0; i < vals.length; i++) {
      var role = String(vals[i][6] || "CHILD").trim().toUpperCase();
      if (role !== "PARENT") {
        dcSheet.getRange(i + 2, 17, 1, 3).setValues([[false, false, false]]);
      }
    }
  }
  writeMetaKey("migrated_v2_defaults", "true");
  meta["migrated_v2_defaults"] = "true";
}

function getAppReleaseObj(meta) {
  var rawAllowed = String(meta["allowed_update_devices"] || "").trim();
  var allowedList = [];
  if (rawAllowed) {
    var parts = rawAllowed.split(",");
    for (var i = 0; i < parts.length; i++) {
      var trimmed = String(parts[i] || "").trim();
      if (trimmed) allowedList.push(trimmed);
    }
  }
  return {
    latestVersionCode: safeNumCell(meta["latest_version_code"], 1),
    latestVersionName: String(meta["latest_version_name"] || "1.0"),
    apkDownloadUrl: String(meta["apk_download_url"] || ""),
    forceUpdate: parseBoolCell(meta["force_update"], false),
    releaseNotes: String(meta["release_notes"] || ""),
    updateScope: String(meta["update_scope"] || "ALL").trim() || "ALL",
    allowedDeviceIds: allowedList
  };
}

function jsonOut(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

function formatDateCell(val, disp, pattern) {
  if (val instanceof Date) {
    return Utilities.formatDate(val, Session.getScriptTimeZone(), pattern);
  }
  return String(disp || val || "");
}

function upsertRow(sheet, tx) {
  var idStr = String(tx.id);
  var lastRow = sheet.getLastRow();
  var foundRow = -1;
  if (lastRow > 1) {
    var ids = sheet.getRange(2, 1, lastRow - 1, 1).getDisplayValues();
    for (var i = 0; i < ids.length; i++) {
      if (String(ids[i][0]).trim() === idStr) {
        foundRow = i + 2;
        break;
      }
    }
  }
  var rowValues = [
    tx.id,
    "'" + String(tx.dateStr || ""),
    "'" + String(tx.monthStr || ""),
    String(tx.type || "EXPENSE"),
    String(tx.category || "Personal"),
    Number(tx.amount || 0),
    String(tx.paymentMethod || "Cash"),
    String(tx.note || ""),
    Number(tx.createdAt || new Date().getTime()),
    new Date().toISOString()
  ];
  if (foundRow > 0) {
    sheet.getRange(foundRow, 1, 1, rowValues.length).setValues([rowValues]);
  } else {
    sheet.appendRow(rowValues);
  }
}

function readAllRows(sheet) {
  var lastRow = sheet.getLastRow();
  var rows = [];
  if (lastRow > 1) {
    var range = sheet.getRange(2, 1, lastRow - 1, 9);
    var data = range.getValues();
    var disp = range.getDisplayValues();
    for (var i = 0; i < data.length; i++) {
      var r = data[i];
      var d = disp[i];
      if (r[0] !== "" && r[0] !== null) {
        var dateStr = formatDateCell(r[1], d[1], "yyyy-MM-dd").replace(/^'/, "");
        var monthStr = formatDateCell(r[2], d[2], "yyyy-MM").replace(/^'/, "");
        rows.push({
          id: Number(r[0]) || (i + 1),
          dateStr: dateStr,
          monthStr: monthStr,
          type: String(d[3] || r[3] || "EXPENSE"),
          category: String(d[4] || r[4] || "Personal"),
          amount: Number(r[5] || 0),
          paymentMethod: String(d[6] || r[6] || "Cash"),
          note: String(d[7] || r[7] || ""),
          createdAt: Number(r[8] || new Date().getTime())
        });
      }
    }
  }
  return rows;
}

function doGet(e) {
  try {
    var action = (e && e.parameter && e.parameter.action) ? String(e.parameter.action) : "";
    if (action === "meta_status") {
      var meta = readMetaMap();
      var hasPin = Boolean(meta["pin_hash"] && meta["pin_hash"].length > 0);
      return jsonOut({
        status: "ok",
        scriptVersion: SCRIPT_VERSION,
        pinConfigured: hasPin,
        appRelease: getAppReleaseObj(meta)
      });
    }
    var sheet = getFinanceSheet();
    var rows = readAllRows(sheet);
    return jsonOut({
      status: "ok",
      count: rows.length,
      rows: rows
    });
  } catch (err) {
    return jsonOut({ status: "error", message: String(err) });
  }
}

function doPost(e) {
  var lock = LockService.getScriptLock();
  var lockAcquired = false;
  try {
    var body = JSON.parse(e.postData.contents || "{}");
    var action = body.action || "UPSERT";

    if (action === "meta_status") {
      var meta0 = readMetaMap();
      return jsonOut({
        status: "ok",
        scriptVersion: SCRIPT_VERSION,
        pinConfigured: Boolean(meta0["pin_hash"] && meta0["pin_hash"].length > 0),
        appRelease: getAppReleaseObj(meta0)
      });
    }

    lockAcquired = lock.tryLock(10000);
    if (!lockAcquired) {
      return jsonOut({ status: "error", message: "Server busy, please retry." });
    }

    if (action === "device_ping") {
      var devId = String(body.deviceId || "").trim();
      if (!devId) return jsonOut({ status: "error", message: "Missing deviceId" });
      var dcSheet = getDeviceControlSheet();
      var meta1 = readMetaMap();
      migrateLegacyChildRowsIfNeeded(dcSheet, meta1);
      var rowIdx = findDeviceRowIndex(dcSheet, devId);
      var nowIso = new Date().toISOString();
      var devObj;
      if (rowIdx > 0) {
        var cur = dcSheet.getRange(rowIdx, 1, 1, 20).getDisplayValues()[0];
        var telemetryCols = [
          devId,
          String(cur[1] || body.brandModel || "Android Device"),
          String(body.brandModel || cur[2] || "Android Device"),
          String(body.androidVersion || cur[3] || "Android"),
          String(body.appVersionName || cur[4] || "1.0"),
          Number(body.appVersionCode !== undefined ? body.appVersionCode : cur[5]) || 1,
          String(body.role || cur[6] || "CHILD"),
          nowIso,
          safeNumCell(body.healthScore, safeNumCell(cur[8], 100)),
          safeNumCell(body.ramUsagePct, safeNumCell(cur[9], 0)),
          safeNumCell(body.storageUsagePct, safeNumCell(cur[10], 0)),
          safeNumCell(body.batteryPct, safeNumCell(cur[11], 0))
        ];
        // Update telemetry columns 1..12 only so concurrent parent policy changes in cols 13..20 are never overwritten
        dcSheet.getRange(rowIdx, 1, 1, 12).setValues([telemetryCols]);
        var fullRow = telemetryCols.concat([
          parseBoolCell(cur[12], true),
          parseBoolCell(cur[13], true),
          parseBoolCell(cur[14], true),
          parseBoolCell(cur[15], true),
          parseBoolCell(cur[16], false),
          parseBoolCell(cur[17], false),
          parseBoolCell(cur[18], false),
          parseBoolCell(cur[19], false)
        ]);
        devObj = rowToDeviceObj(fullRow);
      } else {
        var roleUpper = String(body.role || "CHILD").toUpperCase();
        var isParentRole = (roleUpper === "PARENT");
        var newRow = [
          devId,
          String(body.brandModel || "Android Device"),
          String(body.brandModel || "Android Device"),
          String(body.androidVersion || "Android"),
          String(body.appVersionName || "1.0"),
          safeNumCell(body.appVersionCode, 1),
          roleUpper,
          nowIso,
          safeNumCell(body.healthScore, 100),
          safeNumCell(body.ramUsagePct, 0),
          safeNumCell(body.storageUsagePct, 0),
          safeNumCell(body.batteryPct, 0),
          true,
          true,
          true,
          true,
          isParentRole,
          isParentRole,
          isParentRole,
          false
        ];
        dcSheet.appendRow(newRow);
        devObj = rowToDeviceObj(newRow);
      }
      return jsonOut({
        status: "ok",
        scriptVersion: SCRIPT_VERSION,
        device: devObj,
        pinConfigured: Boolean(meta1["pin_hash"] && meta1["pin_hash"].length > 0),
        appRelease: getAppReleaseObj(meta1)
      });
    }

    if (action === "parent_set_pin") {
      var newHash = String(body.pinHash || "").trim();
      var oldHash = String(body.oldPinHash || "").trim();
      if (!newHash) return jsonOut({ status: "error", message: "Missing pinHash" });
      var meta2 = readMetaMap();
      var existingHash = String(meta2["pin_hash"] || "").trim();
      if (existingHash && existingHash !== oldHash) {
        return jsonOut({
          status: "error",
          code: "PIN_ALREADY_SET",
          message: "Parent PIN is already configured on server. Enter existing PIN."
        });
      }
      writeMetaKey("pin_hash", newHash);
      return jsonOut({ status: "ok", pinConfigured: true });
    }

    if (action === "parent_verify_pin") {
      var checkHash = String(body.pinHash || "").trim();
      var meta3 = readMetaMap();
      var savedHash = String(meta3["pin_hash"] || "").trim();
      if (!savedHash) {
        return jsonOut({ status: "ok", verified: false, pinConfigured: false });
      }
      return jsonOut({
        status: "ok",
        verified: checkHash === savedHash,
        pinConfigured: true
      });
    }

    if (action === "parent_fetch") {
      var authHash = String(body.pinHash || "").trim();
      var meta4 = readMetaMap();
      var validHash = String(meta4["pin_hash"] || "").trim();
      if (!validHash || authHash !== validHash) {
        return jsonOut({ status: "error", code: "UNAUTHORIZED", message: "Invalid Parent PIN" });
      }
      return jsonOut({
        status: "ok",
        scriptVersion: SCRIPT_VERSION,
        pinConfigured: true,
        devices: readAllDevices(),
        appRelease: getAppReleaseObj(meta4)
      });
    }

    if (action === "parent_update_device") {
      var authHash2 = String(body.pinHash || "").trim();
      var meta5 = readMetaMap();
      if (!meta5["pin_hash"] || authHash2 !== String(meta5["pin_hash"]).trim()) {
        return jsonOut({ status: "error", code: "UNAUTHORIZED", message: "Invalid Parent PIN" });
      }
      var targetId = String(body.targetDeviceId || "").trim();
      var dcSheet2 = getDeviceControlSheet();
      var tRow = findDeviceRowIndex(dcSheet2, targetId);
      if (tRow < 0) return jsonOut({ status: "error", message: "Target device not found" });
      var curRow = dcSheet2.getRange(tRow, 1, 1, 20).getDisplayValues()[0];
      var pol = body.policy || {};
      curRow[1] = String(body.aliasName !== undefined ? body.aliasName : curRow[1]).trim() || curRow[2];
      curRow[12] = parseBoolCell(pol.workstation, true);
      curRow[13] = parseBoolCell(pol.modules, true);
      curRow[14] = parseBoolCell(pol.reports, true);
      curRow[15] = parseBoolCell(pol.botApi, true);
      curRow[16] = parseBoolCell(pol.telegramBot, false);
      curRow[17] = parseBoolCell(pol.smartFinance, false);
      curRow[18] = parseBoolCell(pol.voiceChanger, false);
      curRow[19] = parseBoolCell(pol.isPaused, false);
      dcSheet2.getRange(tRow, 1, 1, 20).setValues([curRow]);
      return jsonOut({ status: "ok", device: rowToDeviceObj(curRow) });
    }

    if (action === "parent_delete_device") {
      var authHash3 = String(body.pinHash || "").trim();
      var meta6 = readMetaMap();
      if (!meta6["pin_hash"] || authHash3 !== String(meta6["pin_hash"]).trim()) {
        return jsonOut({ status: "error", code: "UNAUTHORIZED", message: "Invalid Parent PIN" });
      }
      var delId = String(body.targetDeviceId || "").trim();
      var dcSheet3 = getDeviceControlSheet();
      var dRow = findDeviceRowIndex(dcSheet3, delId);
      if (dRow > 0) {
        dcSheet3.deleteRow(dRow);
      }
      return jsonOut({ status: "ok", deletedId: delId });
    }

    if (action === "parent_update_app_release") {
      var authHash4 = String(body.pinHash || "").trim();
      var meta7 = readMetaMap();
      if (!meta7["pin_hash"] || authHash4 !== String(meta7["pin_hash"]).trim()) {
        return jsonOut({ status: "error", code: "UNAUTHORIZED", message: "Invalid Parent PIN" });
      }
      var rel = body.appRelease || {};
      var allowedArr = Array.isArray(rel.allowedDeviceIds) ? rel.allowedDeviceIds : [];
      var cleanedAllowed = [];
      for (var k = 0; k < allowedArr.length; k++) {
        var dev = String(allowedArr[k] || "").trim();
        if (dev) cleanedAllowed.push(dev);
      }
      writeMetaKey("latest_version_code", safeNumCell(rel.latestVersionCode, 1));
      writeMetaKey("latest_version_name", String(rel.latestVersionName || "1.0").trim());
      writeMetaKey("apk_download_url", String(rel.apkDownloadUrl || "").trim());
      writeMetaKey("force_update", Boolean(rel.forceUpdate));
      writeMetaKey("release_notes", String(rel.releaseNotes || "").trim());
      writeMetaKey("update_scope", String(rel.updateScope || "ALL").trim() || "ALL");
      writeMetaKey("allowed_update_devices", cleanedAllowed.join(","));
      var updatedMeta = readMetaMap();
      return jsonOut({ status: "ok", scriptVersion: SCRIPT_VERSION, appRelease: getAppReleaseObj(updatedMeta) });
    }

    // SmartFinance Actions (Strictly Isolated on SmartFinance Tab)
    var sheet = getFinanceSheet();

    if (action === "UPSERT" && body.transaction) {
      upsertRow(sheet, body.transaction);
      return jsonOut({ status: "ok", action: "UPSERT" });
    }

    if (action === "SYNC_ALL" && body.transactions) {
      for (var i = 0; i < body.transactions.length; i++) {
        upsertRow(sheet, body.transactions[i]);
      }
      return jsonOut({
        status: "ok",
        action: "SYNC_ALL",
        syncedCount: body.transactions.length
      });
    }

    if (action === "DELETE" && body.id !== undefined) {
      var idStr = String(body.id).trim();
      var lastRow = sheet.getLastRow();
      if (lastRow > 1) {
        var ids = sheet.getRange(2, 1, lastRow - 1, 1).getDisplayValues();
        for (var j = ids.length - 1; j >= 0; j--) {
          if (String(ids[j][0]).trim() === idStr) {
            sheet.deleteRow(j + 2);
          }
        }
      }
      return jsonOut({ status: "ok", action: "DELETE" });
    }

    var rows = readAllRows(sheet);
    return jsonOut({
      status: "ok",
      count: rows.length,
      rows: rows
    });
  } catch (err) {
    return jsonOut({
      status: "error",
      message: String(err)
    });
  } finally {
    if (lockAcquired) {
      try { lock.releaseLock(); } catch (ignoreErr) {}
    }
  }
}"""

    fun isSpreadsheetViewLinkInsteadOfWebhook(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim().lowercase(Locale.US)
        return trimmed.contains("docs.google.com/spreadsheets")
    }

    fun isValidWebhookUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (isSpreadsheetViewLinkInsteadOfWebhook(trimmed)) return false
        return trimmed.startsWith("https://", ignoreCase = true) && trimmed.length > 15
    }

    fun isHtmlLoginOrErrorResponse(responseText: String): Boolean {
        val t = responseText.trimStart().lowercase(Locale.US)
        return t.isBlank() || t.startsWith("<") || t.contains("accounts.google.com")
    }

    suspend fun upsertTransactionToSheet(
        webAppUrl: String,
        transaction: FinanceTransactionEntity
    ): GoogleSheetSyncResult = withContext(Dispatchers.IO) {
        if (!isValidWebhookUrl(webAppUrl)) {
            return@withContext GoogleSheetSyncResult(
                success = false,
                message = "Invalid Google Sheet Web App URL. Must start with https://script.google.com/..."
            )
        }
        try {
            val payload = JSONObject().apply {
                put("action", "UPSERT")
                put("transaction", transactionToJson(transaction))
            }
            val responseText = executeAppsScriptPost(webAppUrl.trim(), payload.toString())
            if (isHtmlLoginOrErrorResponse(responseText)) {
                return@withContext GoogleSheetSyncResult(
                    success = false,
                    message = "Apps Script returned HTML login page. Set 'Who has access: Anyone' in Deploy -> Manage deployments."
                )
            }
            val json = runCatching { JSONObject(responseText) }.getOrNull()
            val isOk = json?.optString("status").equals("ok", ignoreCase = true) || responseText.contains("\"ok\"", ignoreCase = true)
            if (isOk) {
                GoogleSheetSyncResult(
                    success = true,
                    message = "Synced #${transaction.id} to Google Sheet",
                    syncedCount = 1
                )
            } else {
                val errMsg = json?.optString("message")?.takeIf { it.isNotBlank() } ?: "Google Sheet rejected request"
                GoogleSheetSyncResult(success = false, message = errMsg)
            }
        } catch (e: Exception) {
            GoogleSheetSyncResult(
                success = false,
                message = "Google Sheet Sync Failed: ${e.localizedMessage ?: "Network Error"}"
            )
        }
    }

    suspend fun deleteTransactionFromSheet(
        webAppUrl: String,
        id: Long
    ): GoogleSheetSyncResult = withContext(Dispatchers.IO) {
        if (!isValidWebhookUrl(webAppUrl)) {
            return@withContext GoogleSheetSyncResult(
                success = false,
                message = "Invalid Google Sheet Web App URL."
            )
        }
        try {
            val payload = JSONObject().apply {
                put("action", "DELETE")
                put("id", id)
            }
            val responseText = executeAppsScriptPost(webAppUrl.trim(), payload.toString())
            if (isHtmlLoginOrErrorResponse(responseText)) {
                return@withContext GoogleSheetSyncResult(
                    success = false,
                    message = "Apps Script access error. Deploy Web App as 'Anyone'."
                )
            }
            val isOk = responseText.contains("\"ok\"", ignoreCase = true)
            GoogleSheetSyncResult(
                success = isOk,
                message = if (isOk) "Deleted #$id from Google Sheet" else "Delete request sent to Sheet"
            )
        } catch (e: Exception) {
            GoogleSheetSyncResult(
                success = false,
                message = "Sheet Delete Error: ${e.localizedMessage ?: "Network Error"}"
            )
        }
    }

    suspend fun syncAllTransactionsToSheet(
        webAppUrl: String,
        transactions: List<FinanceTransactionEntity>
    ): GoogleSheetSyncResult = withContext(Dispatchers.IO) {
        if (!isValidWebhookUrl(webAppUrl)) {
            return@withContext GoogleSheetSyncResult(
                success = false,
                message = "Please enter a valid Google Apps Script Web App URL (https://script.google.com/...)"
            )
        }
        try {
            val arr = JSONArray()
            transactions.forEach { tx ->
                arr.put(transactionToJson(tx))
            }
            val payload = JSONObject().apply {
                put("action", "SYNC_ALL")
                put("transactions", arr)
            }
            val responseText = executeAppsScriptPost(webAppUrl.trim(), payload.toString())
            if (isHtmlLoginOrErrorResponse(responseText)) {
                return@withContext GoogleSheetSyncResult(
                    success = false,
                    message = "Apps Script returned HTML login page. Set 'Who has access: Anyone' in Deployments."
                )
            }
            val json = runCatching { JSONObject(responseText) }.getOrNull()
            val isOk = json?.optString("status").equals("ok", ignoreCase = true) || responseText.contains("\"ok\"", ignoreCase = true)
            if (isOk) {
                GoogleSheetSyncResult(
                    success = true,
                    message = "Successfully synced ${transactions.size} record(s) to Google Sheet!",
                    syncedCount = transactions.size
                )
            } else {
                val errMsg = json?.optString("message")?.takeIf { it.isNotBlank() }
                    ?: "Ensure Web App is deployed with 'Who has access: Anyone'."
                GoogleSheetSyncResult(success = false, message = errMsg)
            }
        } catch (e: Exception) {
            GoogleSheetSyncResult(
                success = false,
                message = "Connection failed: ${e.localizedMessage ?: "Check internet & URL"}"
            )
        }
    }

    suspend fun pullTransactionsFromSheet(
        webAppUrl: String
    ): GoogleSheetSyncResult = withContext(Dispatchers.IO) {
        if (!isValidWebhookUrl(webAppUrl)) {
            return@withContext GoogleSheetSyncResult(
                success = false,
                message = "Please enter a valid Google Apps Script Web App URL (https://script.google.com/...)"
            )
        }
        try {
            val responseText = executeAppsScriptGet(webAppUrl.trim())
            if (isHtmlLoginOrErrorResponse(responseText)) {
                return@withContext GoogleSheetSyncResult(
                    success = false,
                    message = "Apps Script returned HTML login page. Redeploy Web App with 'Who has access: Anyone'."
                )
            }
            val json = JSONObject(responseText)
            val status = json.optString("status", "")
            if (!status.equals("ok", ignoreCase = true)) {
                val errMsg = json.optString("message", "Unexpected response from Google Sheet")
                return@withContext GoogleSheetSyncResult(success = false, message = errMsg)
            }
            val rowsArray = json.optJSONArray("rows") ?: JSONArray()
            val pulled = mutableListOf<FinanceTransactionEntity>()
            val fallbackToday = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            for (i in 0 until rowsArray.length()) {
                val item = rowsArray.optJSONObject(i) ?: continue
                val id = item.optLong("id", 0L)
                val amount = item.optDouble("amount", 0.0)
                if (amount <= 0.0) continue
                val rawDate = item.optString("dateStr", "").trim().removePrefix("'").take(10)
                val dateStr = if (rawDate.isNotBlank()) rawDate else fallbackToday
                val rawMonth = item.optString("monthStr", "").trim().removePrefix("'").take(7)
                val monthStr = if (rawMonth.matches(Regex("\\d{4}-\\d{2}"))) {
                    rawMonth
                } else if (dateStr.length >= 7) {
                    dateStr.substring(0, 7)
                } else {
                    fallbackToday.substring(0, 7)
                }
                val type = if (item.optString("type", "EXPENSE").equals("INCOME", ignoreCase = true)) {
                    "INCOME"
                } else {
                    "EXPENSE"
                }
                pulled.add(
                    FinanceTransactionEntity(
                        id = if (id > 0L) id else 0L,
                        type = type,
                        amount = amount,
                        category = item.optString("category", "Personal").ifBlank { "Personal" },
                        paymentMethod = item.optString("paymentMethod", "Cash").ifBlank { "Cash" },
                        dateStr = dateStr,
                        monthStr = monthStr,
                        note = item.optString("note", ""),
                        syncStatus = "SYNCED",
                        createdAt = item.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
            GoogleSheetSyncResult(
                success = true,
                message = "Connected! Pulled ${pulled.size} record(s) from Google Sheet.",
                syncedCount = pulled.size,
                pulledTransactions = pulled
            )
        } catch (e: Exception) {
            GoogleSheetSyncResult(
                success = false,
                message = "Could not read Google Sheet: ${e.localizedMessage ?: "Ensure Web App is deployed with 'Anyone' access."}"
            )
        }
    }

    private fun transactionToJson(tx: FinanceTransactionEntity): JSONObject {
        return JSONObject().apply {
            put("id", tx.id)
            put("type", tx.type)
            put("amount", tx.amount)
            put("category", tx.category)
            put("paymentMethod", tx.paymentMethod)
            put("dateStr", tx.dateStr)
            put("monthStr", tx.monthStr)
            put("note", tx.note)
            put("createdAt", tx.createdAt)
        }
    }

    internal fun executeAppsScriptPost(urlStr: String, jsonBody: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            instanceFollowRedirects = false
            connectTimeout = 15000
            readTimeout = 15000
            doInput = true
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
        }
        conn.outputStream.use { os ->
            os.write(jsonBody.toByteArray(StandardCharsets.UTF_8))
            os.flush()
        }
        val code = conn.responseCode
        if (code in listOf(301, 302, 303, 307, 308)) {
            val redirectUrl = conn.getHeaderField("Location")
            conn.disconnect()
            if (!redirectUrl.isNullOrBlank()) {
                return executeAppsScriptGet(redirectUrl)
            }
            return "{\"status\":\"error\",\"message\":\"Empty redirect from Apps Script\"}"
        }
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.let {
            BufferedReader(InputStreamReader(it, StandardCharsets.UTF_8)).use { r -> r.readText() }
        }.orEmpty()
        conn.disconnect()
        return text
    }

    internal fun executeAppsScriptGet(urlStr: String, maxRedirects: Int = 5): String {
        var currentUrl = urlStr
        var redirects = 0
        while (redirects < maxRedirects) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 15000
                readTimeout = 15000
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) break
                currentUrl = location
                redirects++
                continue
            }
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let {
                BufferedReader(InputStreamReader(it, StandardCharsets.UTF_8)).use { r -> r.readText() }
            }.orEmpty()
            conn.disconnect()
            return text
        }
        throw IllegalStateException("Too many redirects from Google Apps Script URL")
    }
}
