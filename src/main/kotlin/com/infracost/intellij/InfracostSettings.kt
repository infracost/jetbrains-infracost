package com.infracost.intellij

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.openapi.options.Configurable
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.ui.TextFieldWithBrowseButton
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.FormBuilder
import com.intellij.util.xmlb.XmlSerializerUtil
import javax.swing.JCheckBox
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JSpinner
import javax.swing.JTextField
import javax.swing.SpinnerNumberModel

@State(
    name = "com.infracost.intellij.InfracostSettingsState",
    storages = [Storage("infracost.xml")],
)
class InfracostSettingsState : PersistentStateComponent<InfracostSettingsState?> {
  var serverPath: String = ""
  var runParamsCacheTTLSeconds: Int = 300
  var debugUIAddress: String = ""
  var enableDiagnostics: Boolean = true
  var debug: Boolean = false
  var traceLevel: String = "off"

  /**
   * Estimate Bicep files. Off by default because estimating one compiles it, which needs the
   * Bicep CLI on PATH and downloads any modules it references from their registries.
   *
   * This state is application-level (see [instance]), so it is stored in the IDE configuration
   * directory rather than in `.idea/` — a repository cannot enable it by committing project
   * settings. [InfracostLspServerDescriptor.isBicepEnabled] adds the trusted-project check on
   * top.
   */
  var enableBicep: Boolean = false

  override fun getState(): InfracostSettingsState = this

  override fun loadState(state: InfracostSettingsState) {
    XmlSerializerUtil.copyBean(state, this)
  }

  companion object {
    val instance: InfracostSettingsState
      get() = ApplicationManager.getApplication().getService(InfracostSettingsState::class.java)
  }
}

class InfracostSettingsConfigurable : Configurable {
  private var panel: JPanel? = null
  private var serverPathField: TextFieldWithBrowseButton? = null
  private var cacheTTLSpinner: JSpinner? = null
  private var debugUIField: JTextField? = null
  private var enableDiagnosticsCheckbox: JCheckBox? = null
  private var enableBicepCheckbox: JCheckBox? = null
  private var debugCheckbox: JCheckBox? = null
  private var traceLevelCombo: JComboBox<String>? = null

  override fun getDisplayName(): String = "Infracost"

  override fun createComponent(): JComponent {
    serverPathField =
        TextFieldWithBrowseButton().apply {
          addBrowseFolderListener(
              ProjectManager.getInstance().defaultProject,
              FileChooserDescriptorFactory.createSingleFileDescriptor()
                  .withTitle("Infracost LSP Binary")
                  .withDescription("Path to infracost-ls binary. Leave empty to use PATH."),
          )
        }

    cacheTTLSpinner = JSpinner(SpinnerNumberModel(300, 0, Int.MAX_VALUE, 1))

    debugUIField = JTextField()

    enableDiagnosticsCheckbox = JCheckBox("Show inline diagnostics")
    enableBicepCheckbox =
        JCheckBox("Estimate Bicep files (requires the Bicep CLI; downloads referenced modules)")
    debugCheckbox = JCheckBox("Enable debug logging")
    traceLevelCombo = JComboBox(arrayOf("off", "messages", "verbose"))

    panel =
        FormBuilder.createFormBuilder()
            .addLabeledComponent(JBLabel("Server path:"), serverPathField!!, 1, true)
            .addLabeledComponent(JBLabel("Cache TTL (seconds):"), cacheTTLSpinner!!, 1, false)
            .addComponent(enableDiagnosticsCheckbox!!, 1)
            .addComponent(enableBicepCheckbox!!, 1)
            .addComponent(debugCheckbox!!, 1)
            .addLabeledComponent(JBLabel("Trace level:"), traceLevelCombo!!, 1, false)
            .addLabeledComponent(JBLabel("Debug UI address:"), debugUIField!!, 1, false)
            .addComponentFillVertically(JPanel(), 0)
            .panel

    return panel!!
  }

  override fun getPreferredFocusedComponent(): JComponent? = serverPathField

  override fun isModified(): Boolean {
    val settings = InfracostSettingsState.instance
    val path = serverPathField ?: return false
    val ttl = cacheTTLSpinner ?: return false
    val debugUI = debugUIField ?: return false
    return path.text != settings.serverPath ||
        (ttl.value as Int) != settings.runParamsCacheTTLSeconds ||
        debugUI.text != settings.debugUIAddress ||
        enableDiagnosticsCheckbox?.isSelected != settings.enableDiagnostics ||
        enableBicepCheckbox?.isSelected != settings.enableBicep ||
        debugCheckbox?.isSelected != settings.debug ||
        (traceLevelCombo?.selectedItem as? String) != settings.traceLevel
  }

  override fun apply() {
    val settings = InfracostSettingsState.instance
    settings.serverPath = serverPathField?.text ?: return
    settings.runParamsCacheTTLSeconds = (cacheTTLSpinner?.value as? Int) ?: return
    settings.debugUIAddress = debugUIField?.text ?: return
    settings.enableDiagnostics = enableDiagnosticsCheckbox?.isSelected ?: true
    settings.enableBicep = enableBicepCheckbox?.isSelected ?: false
    settings.debug = debugCheckbox?.isSelected ?: false
    settings.traceLevel = (traceLevelCombo?.selectedItem as? String) ?: "off"
  }

  override fun reset() {
    val settings = InfracostSettingsState.instance
    serverPathField?.text = settings.serverPath
    cacheTTLSpinner?.value = settings.runParamsCacheTTLSeconds
    debugUIField?.text = settings.debugUIAddress
    enableDiagnosticsCheckbox?.isSelected = settings.enableDiagnostics
    enableBicepCheckbox?.isSelected = settings.enableBicep
    debugCheckbox?.isSelected = settings.debug
    traceLevelCombo?.selectedItem = settings.traceLevel
  }

  override fun disposeUIResources() {
    panel = null
    serverPathField = null
    cacheTTLSpinner = null
    debugUIField = null
    enableDiagnosticsCheckbox = null
    enableBicepCheckbox = null
    debugCheckbox = null
    traceLevelCombo = null
  }
}
