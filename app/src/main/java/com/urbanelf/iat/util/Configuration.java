/*
 * This file is part of Invision Archive Tools (IAT).
 *
 * Copyright (C) 2025 - 2026 Mark Fisher
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see https://www.gnu.org/licenses/.
 */

package com.urbanelf.iat.util;

import com.urbanelf.iat.Core;
import com.urbanelf.iat.ui.Colors;
import com.urbanelf.iat.ui.Fonts;

import org.json.JSONObject;

import java.awt.Color;
import java.awt.Component;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

public class Configuration {
    private static final String TAG = Configuration.class.getSimpleName();

    public static final String KEEP_POST_RES_LOCAL = "keep_post_res_local";
    public static final String DO_CREDENTIAL_LOAD_PROMPT = "do_credential_load_prompt";
    public static final String AUTO_PURGE_LOGS = "auto_purge_logs";
    public static final String DEBUG_MODE = "debug_mode";

    public static void showDialog(Component parent) {
        UIUtils.executeOnSwingThread(() -> {
            JCheckBox keepPostResLocal = new JCheckBox("Keep Post Resources Local", false);
            keepPostResLocal.addActionListener(event -> saveSetting(KEEP_POST_RES_LOCAL, keepPostResLocal.isSelected()));

            JCheckBox doCredentialLoadPrompt = new JCheckBox("Ask For Credential Before Archiving", true);
            doCredentialLoadPrompt.addActionListener(event -> saveSetting(DO_CREDENTIAL_LOAD_PROMPT, doCredentialLoadPrompt.isSelected()));

            JCheckBox autoPurgeLogs = new JCheckBox("Automatically Purge App Logs (30 day lifespan)", true);
            autoPurgeLogs.addActionListener(event -> saveSetting(AUTO_PURGE_LOGS, autoPurgeLogs.isSelected()));

            JCheckBox debugMode = new JCheckBox("Debug Mode", false);
            debugMode.addActionListener(event -> saveSetting(DEBUG_MODE, debugMode.isSelected()));

            // Load settings
            loadSetting(KEEP_POST_RES_LOCAL, Boolean.class, keepPostResLocal::setSelected);
            loadSetting(DO_CREDENTIAL_LOAD_PROMPT, Boolean.class, doCredentialLoadPrompt::setSelected);
            loadSetting(AUTO_PURGE_LOGS, Boolean.class, autoPurgeLogs::setSelected);
            loadSetting(DEBUG_MODE, Boolean.class, debugMode::setSelected);

            // Construct panel
            JPanel mainPanel = new JPanel();
            mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
            mainPanel.add(keepPostResLocal);
            mainPanel.add(Box.createVerticalStrut(4));
            mainPanel.add(createInfoLabel("""
                    <html><body style='width: 400px'>
                    May drastically increase size of your archives. When enabled,
                    images that were inserted into archived posts will be downloaded
                    into the archive, making them fully independent from the Internet. (Default: Disabled)
                    </body></html>"""));
            mainPanel.add(Box.createVerticalStrut(8));
            mainPanel.add(doCredentialLoadPrompt);
            mainPanel.add(Box.createVerticalStrut(4));
            mainPanel.add(createInfoLabel("""
                    <html><body style='width: 400px'>
                    If you set a credential earlier, this option controls whether you will be asked
                    if would you like to load it before you archiving. This is convenient because their
                    encryption prevents automatically loading them, and you may forget to do so beforehand.
                    (Default: Enabled)
                    </body></html>"""));
            mainPanel.add(Box.createVerticalStrut(8));
            mainPanel.add(autoPurgeLogs);
            mainPanel.add(Box.createVerticalStrut(4));
            mainPanel.add(createInfoLabel("""
                    <html><body style='width: 400px'>
                    Logs are useful for reporting and troubleshooting bugs. Enabling this
                    setting saves a small amount of storage, but may risk losing valuable information
                    if you choose to report an issue later. (Default: Enabled)
                    </body></html>"""));
            mainPanel.add(Box.createVerticalStrut(8));
            mainPanel.add(debugMode);
            mainPanel.add(Box.createVerticalStrut(4));
            mainPanel.add(createInfoLabel("""
                    <html><body style='width: 400px'>
                    Enables higher verbosity levels in logs. More sensitive information
                    (certain post contents, post info) may be stored in them during the archiving process.
                    This does NOT include login information, which is inaccessible to the app except through the optional
                    encrypted credential system (<b>Session -> Set Login Credential</b>). (Default: Disabled)
                    </body></html>"""));

            // Show dialog
            JOptionPane.showMessageDialog(
                    parent, mainPanel, "Settings",
                    JOptionPane.PLAIN_MESSAGE);
        });
    }

    private static JLabel createInfoLabel(String text) {
        return new JLabel(text) {
            {
                Color foreground;

                if (ThemeManager.isDark()) {
                    foreground = Colors.INFOTEXT_THEME_DARK;
                } else {
                    foreground = Colors.INFOTEXT_THEME_LIGHT;
                }

                setForeground(foreground);
            }
        };
    }

    public static <T> void loadSetting(
            String key, Class<T> type, Consumer<T> consumer) {

        if (!LocalStorage.has(key)) {
            return;
        }

        Object value = LocalStorage.get(key);
        if (value == JSONObject.NULL || !type.isInstance(value)) {
            Core.warning(TAG, "Failed to load '" + key + "': type mismatch or NULL (expected " + type + ")");
            return;
        }

        consumer.accept(type.cast(value));
    }

    private static void saveSetting(String key, Object value) {
        LocalStorage.put(key, value);
        LocalStorage.serialize();
    }
}
