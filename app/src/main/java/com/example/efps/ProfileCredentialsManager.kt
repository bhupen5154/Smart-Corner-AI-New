package com.example.efps

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

class ProfileCredentialsManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "efps_profile_prefs"
        private const val KEY_LOGIN_ID = "login_id"
        private const val KEY_PASSWORD = "password"
        private const val KEY_FPS_UID = "fps_uid"
    }

    var loginId: String
        get() = prefs.getString(KEY_LOGIN_ID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LOGIN_ID, value.trim()).apply()

    var password: String
        get() = prefs.getString(KEY_PASSWORD, "") ?: ""
        set(value) = prefs.edit().putString(KEY_PASSWORD, value).apply()

    var fpsUid: String
        get() = prefs.getString(KEY_FPS_UID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_FPS_UID, value.trim()).apply()

    fun saveAll(loginId: String, password: String, fpsUid: String) {
        prefs.edit()
            .putString(KEY_LOGIN_ID, loginId.trim())
            .putString(KEY_PASSWORD, password)
            .putString(KEY_FPS_UID, fpsUid.trim())
            .apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    fun hasCredentials(): Boolean {
        return loginId.isNotEmpty() || password.isNotEmpty() || fpsUid.isNotEmpty()
    }

    fun buildAutoFillScript(): String {
        val idJson = JSONObject.quote(loginId)
        val passJson = JSONObject.quote(password)
        val uidJson = JSONObject.quote(fpsUid)

        return """
            (function() {
                var loginIdVal = $idJson;
                var passVal = $passJson;
                var fpsUidVal = $uidJson;
                if (!loginIdVal && !passVal && !fpsUidVal) return;

                function setVal(el, val) {
                    if (!el || !val) return false;
                    if (el.value === val) return true;
                    try {
                        var proto = el.tagName === 'TEXTAREA' ? window.HTMLTextAreaElement.prototype : window.HTMLInputElement.prototype;
                        var setter = Object.getOwnPropertyDescriptor(proto, 'value')?.set;
                        if (setter) { setter.call(el, val); } else { el.value = val; }
                        el.dispatchEvent(new Event('input', { bubbles: true }));
                        el.dispatchEvent(new Event('change', { bubbles: true }));
                        return true;
                    } catch(e) {
                        el.value = val;
                        return true;
                    }
                }

                function tryMatch(el, keywords) {
                    var combined = ((el.id || '') + ' ' + (el.name || '') + ' ' + (el.placeholder || '')).toLowerCase();
                    for (var i = 0; i < keywords.length; i++) {
                        if (combined.indexOf(keywords[i]) !== -1) return true;
                    }
                    return false;
                }

                var inputs = document.querySelectorAll('input:not([type="hidden"]):not([type="submit"]):not([type="button"]):not([type="checkbox"]):not([type="radio"])');
                for (var i = 0; i < inputs.length; i++) {
                    var inp = inputs[i];
                    var type = (inp.type || 'text').toLowerCase();
                    if (type === 'password') {
                        setVal(inp, passVal);
                    } else if (tryMatch(inp, ['fpsuid', 'fps_uid', 'fpsid', 'fpscode', 'shopno'])) {
                        setVal(inp, fpsUidVal);
                    } else if (tryMatch(inp, ['login', 'userid', 'username', 'user_id', 'txtuser'])) {
                        if (!tryMatch(inp, ['ration'])) {
                            setVal(inp, loginIdVal);
                        }
                    }
                }
            })();
        """.trimIndent()
    }
}
