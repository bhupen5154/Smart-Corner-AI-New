package com.example.efps

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

/**
 * Manages local, secure on-device storage of Profile Credentials:
 * - Login ID
 * - Password
 * - FPSUID
 * Completely stored inside phone's private SharedPreferences with zero external transfer.
 */
class ProfileCredentialsManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("efps_profile_credentials", Context.MODE_PRIVATE)

    companion object {
        const val KEY_LOGIN_ID = "profile_login_id"
        const val KEY_PASSWORD = "profile_password"
        const val KEY_FPS_UID = "profile_fps_uid"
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

    fun save(loginIdVal: String, passwordVal: String, fpsUidVal: String) {
        prefs.edit()
            .putString(KEY_LOGIN_ID, loginIdVal.trim())
            .putString(KEY_PASSWORD, passwordVal)
            .putString(KEY_FPS_UID, fpsUidVal.trim())
            .apply()
    }

    fun hasSavedCredentials(): Boolean {
        return loginId.isNotBlank() || password.isNotBlank() || fpsUid.isNotBlank()
    }

    /**
     * Returns a lightweight JavaScript snippet that attempts to auto-fill
     * Login ID, Password, and FPSUID into the login form inputs on the eFPS portal.
     */
    fun getAutoFillScript(): String {
        val json = JSONObject()
        json.put("loginId", loginId)
        json.put("password", password)
        json.put("fpsUid", fpsUid)

        return """
            (function() {
                try {
                    const creds = $json;
                    if (!creds.loginId && !creds.password && !creds.fpsUid) return;

                    const url = (window.location.href || "").toLowerCase();
                    if (!url.includes("loginroutingmanager/login") && !url.includes("customcaptcha")) {
                        return;
                    }

                    function setInputValue(el, val) {
                        if (!el || !val || el.value === val) return;
                        el.focus();
                        el.value = val;
                        el.dispatchEvent(new Event('input', { bubbles: true }));
                        el.dispatchEvent(new Event('change', { bubbles: true }));
                        el.dispatchEvent(new Event('blur', { bubbles: true }));
                    }

                    function doFill() {
                        const allInputs = Array.from(document.querySelectorAll('input:not([type="hidden"]):not([type="submit"]):not([type="button"]):not([type="checkbox"]):not([type="radio"])'));
                        if (allInputs.length === 0) return false;

                        // 1. Fill Password
                        const passInput = allInputs.find(i => {
                            const t = (i.type || '').toLowerCase();
                            const name = (i.name || '').toLowerCase();
                            const id = (i.id || '').toLowerCase();
                            const placeholder = (i.placeholder || '').toLowerCase();
                            return t === 'password' || name.includes('pass') || id.includes('pass') || placeholder.includes('pass') || name.includes('pwd') || id.includes('pwd');
                        });
                        if (passInput && creds.password) {
                            setInputValue(passInput, creds.password);
                        }

                        // 2. Fill FPSUID
                        const fpsInput = allInputs.find(i => {
                            const name = (i.name || '').toLowerCase();
                            const id = (i.id || '').toLowerCase();
                            const placeholder = (i.placeholder || '').toLowerCase();
                            return (name.includes('fps') || id.includes('fps') || placeholder.includes('fps'));
                        });
                        if (fpsInput && creds.fpsUid) {
                            setInputValue(fpsInput, creds.fpsUid);
                        }

                        // 3. Fill Login ID / Username
                        const loginInput = allInputs.find(i => {
                            if (i === passInput || i === fpsInput) return false;
                            const name = (i.name || '').toLowerCase();
                            const id = (i.id || '').toLowerCase();
                            const placeholder = (i.placeholder || '').toLowerCase();
                            return (name.includes('user') || id.includes('user') || placeholder.includes('user' ) ||
                                    name.includes('login') || id.includes('login') || placeholder.includes('login') ||
                                    name.includes('uname') || id.includes('uname') || name.includes('id') || id.includes('id'));
                        });

                        if (loginInput && creds.loginId) {
                            setInputValue(loginInput, creds.loginId);
                        } else {
                            const textInputs = allInputs.filter(i => i !== passInput && i !== fpsInput && (i.type === 'text' || i.type === 'email' || !i.type));
                            if (textInputs.length > 0) {
                                const target = textInputs.find(i => !i.value) || textInputs[0];
                                if (target && creds.loginId) {
                                    setInputValue(target, creds.loginId);
                                }
                            }
                        }
                        return true;
                    }

                    if (!doFill()) {
                        let attempts = 0;
                        const fillInterval = setInterval(() => {
                            attempts++;
                            if (doFill() || attempts > 15) {
                                clearInterval(fillInterval);
                            }
                        }, 300);
                    }
                } catch(e) {
                    console.error('Profile auto-fill error:', e);
                }
            })();
        """.trimIndent()
    }
}
