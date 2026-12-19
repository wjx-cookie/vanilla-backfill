package vanillabackfill;

import java.util.List;

/**
 * /version output, from VersionCommand.txt. These are the mod's reported
 * reference values, not the engine's real version: the landing note requires
 * exactly that distinction, so the report says so on its first line.
 */
public final class VersionReport {

    private VersionReport() {}

    public static List<String> lines() {
        return List.of(
                "report=mod_reference_not_engine_version",
                "version_id=26.4",
                "version_name=26.4",
                "data_version=5136 series=main",
                "protocol_version=778 hex=0x30A",
                "build_time=unknown",
                "resource_pack_format=104",
                "data_pack_format=129",
                "stable=true",
                "reference_branch=mc/26.4",
                "target=1.21.1");
    }
}
