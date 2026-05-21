package com.microsoft.azure.vmagent;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;

import com.azure.resourcemanager.compute.models.DiffDiskPlacement;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import org.junit.jupiter.api.Test;

class AzureVMManagementServiceDelegateTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    void applyEphemeralOsDiskPlacementSetsNvmeOnManagedTemplate() throws Exception {
        try (InputStream embeddedTemplate = AzureVMManagementServiceDelegate.class
                .getResourceAsStream("/referenceImageTemplateWithManagedDisk.json")) {
            JsonNode template = MAPPER.readTree(embeddedTemplate);
            AzureVMManagementServiceDelegate.applyEphemeralOsDiskPlacement(
                    template, true, DiffDiskPlacement.NVME_DISK.toString());

            JsonNode osDisk = findVmOsDisk(template);
            assertThat(osDisk.get("caching").asText(), equalTo("ReadOnly"));
            assertThat(osDisk.get("diffDiskSettings").get("option").asText(), equalTo("Local"));
            assertThat(osDisk.get("diffDiskSettings").get("placement").asText(),
                    equalTo(DiffDiskPlacement.NVME_DISK.toString()));
        }
    }

    @Test
    void applyEphemeralOsDiskPlacementSkipsWhenPlacementBlank() throws Exception {
        try (InputStream embeddedTemplate = AzureVMManagementServiceDelegate.class
                .getResourceAsStream("/referenceImageTemplateWithManagedDisk.json")) {
            JsonNode template = MAPPER.readTree(embeddedTemplate);
            JsonNode osDiskBefore = findVmOsDisk(template);
            String diffDiskBefore = osDiskBefore.get("diffDiskSettings").toString();

            AzureVMManagementServiceDelegate.applyEphemeralOsDiskPlacement(template, true, "");

            JsonNode osDiskAfter = findVmOsDisk(template);
            assertThat(osDiskAfter.get("diffDiskSettings").toString(), is(diffDiskBefore));
        }
    }

    private static JsonNode findVmOsDisk(JsonNode template) {
        for (JsonNode resource : template.get("resources")) {
            if (resource.get("type").asText().contains("virtualMachine")) {
                return resource.get("properties").get("storageProfile").get("osDisk");
            }
        }
        throw new AssertionError("virtualMachine osDisk not found");
    }
}
