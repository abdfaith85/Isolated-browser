package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.IsolatedTabState
import com.example.ui.theme.DangerRose
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnvironmentOptionsSheet(
    activeTab: IsolatedTabState,
    onDismiss: () -> Unit,
    onSwitchDesktopUa: () -> Unit,
    onSwitchMobileUa: () -> Unit,
    onOpenInstallXpi: () -> Unit,
    onWipeEnvironment: () -> Unit,
    onCloseEnvironment: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(activeTab.accentColor),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.options_title, activeTab.name),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = stringResource(R.string.isolated_subtitle, activeTab.contextId),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
                if (activeTab.trackersBlocked > 0) {
                    Text(
                        text = "${activeTab.trackersBlocked} محظور",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldShield,
                        modifier = Modifier
                            .background(EmeraldShield.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = SlateBorder)
            Spacer(modifier = Modifier.height(6.dp))

            OptionSheetRow(
                painter = painterResource(R.drawable.ic_desktop),
                title = stringResource(R.string.option_desktop_ua),
                isSelected = activeTab.isDesktopMode,
                tint = TextPrimary,
                onClick = {
                    onSwitchDesktopUa()
                    onDismiss()
                },
                modifier = Modifier.testTag("option_desktop_ua"),
            )

            OptionSheetRow(
                painter = painterResource(R.drawable.ic_phone),
                title = stringResource(R.string.option_mobile_ua),
                isSelected = !activeTab.isDesktopMode,
                tint = TextPrimary,
                onClick = {
                    onSwitchMobileUa()
                    onDismiss()
                },
                modifier = Modifier.testTag("option_mobile_ua"),
            )

            OptionSheetRow(
                painter = painterResource(R.drawable.ic_extension),
                title = stringResource(R.string.option_install_xpi),
                isSelected = false,
                tint = activeTab.accentColor,
                onClick = onOpenInstallXpi,
                modifier = Modifier.testTag("option_install_xpi"),
            )

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = SlateBorder.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(4.dp))

            OptionSheetRow(
                painter = painterResource(R.drawable.ic_delete_sweep),
                title = stringResource(R.string.option_wipe_env),
                isSelected = false,
                tint = DangerRose,
                onClick = {
                    onWipeEnvironment()
                    onDismiss()
                },
                modifier = Modifier.testTag("option_wipe_env"),
            )

            OptionSheetRow(
                icon = Icons.Rounded.Close,
                title = stringResource(R.string.option_close_env),
                isSelected = false,
                tint = DangerRose,
                onClick = {
                    onCloseEnvironment()
                    onDismiss()
                },
                modifier = Modifier.testTag("option_close_env"),
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun OptionSheetRow(
    icon: ImageVector? = null,
    painter: Painter? = null,
    title: String,
    isSelected: Boolean,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            icon != null -> Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
            painter != null -> Icon(
                painter = painter,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = tint,
            modifier = Modifier.weight(1f),
        )
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = EmeraldShield,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun InstallXpiDialog(
    isInstalling: Boolean,
    onDismiss: () -> Unit,
    onInstall: (String) -> Unit,
) {
    var xpiUrl by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isInstalling) onDismiss() },
        containerColor = SlateElevated,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = stringResource(R.string.xpi_dialog_title),
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.xpi_dialog_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(12.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = xpiUrl,
                        onValueChange = { xpiUrl = it },
                        singleLine = true,
                        enabled = !isInstalling,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.xpi_dialog_hint),
                                color = TextMuted,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = TextPrimary,
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = SlateBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("xpi_url_input"),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onInstall(xpiUrl) },
                enabled = !isInstalling && xpiUrl.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = TextPrimary,
                ),
                modifier = Modifier.testTag("xpi_install_button"),
            ) {
                if (isInstalling) {
                    CircularProgressIndicator(
                        color = TextPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Text(text = stringResource(R.string.action_install))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isInstalling,
                modifier = Modifier.testTag("xpi_cancel_button"),
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = TextSecondary,
                )
            }
        },
    )
}
