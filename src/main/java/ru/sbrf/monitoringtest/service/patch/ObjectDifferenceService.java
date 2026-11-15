package ru.sbrf.monitoringtest.service.patch;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ObjectDifferenceService {
    private final PatchGenerateServiceV2 patchGenerateService;
    private final PatchApplyServiceV2 patchApplyService;

    public Patch getPatch(Object source, Object target) {
        return patchGenerateService.getPatch(source, target);
    }

    public JsonNode applyPatch(Object source, Patch patch) {
        if (patch.getVersion() != null && patch.getVersion() != patchApplyService.getVersion()) {
            throw new IllegalArgumentException("Unsupported patch version " + patch.getVersion());
        }
        return patchApplyService.applyPatch(source, patch);
    }
}
