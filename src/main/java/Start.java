import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.client.main.Main;

/**
 * Bienvenido a MCP 1.8.9 para Gradle
 */
public class Start {
    public static void main(String[] args) {
        String assetIndex = System.getProperty("mcp.assetIndex", "1.8");
        String assetsDir = resolveAssetsDir();



        List<String> game = new ArrayList<String>();
        addDefault(game, args, "--version", "GradleMCP");
        addDefault(game, args, "--accessToken", "0");
        addDefault(game, args, "--assetsDir", assetsDir);
        addDefault(game, args, "--assetIndex", assetIndex);
        addDefault(game, args, "--userProperties", "{}");

        String gameDir = System.getProperty("mcp.gameDir");
        if (gameDir != null && !gameDir.trim().isEmpty()) {
            addDefault(game, args, "--gameDir", new File(gameDir).getAbsolutePath());
        }

        File index = new File(assetsDir, "indexes" + File.separator + assetIndex + ".json");
        if (!index.isFile()) {
            System.err.println("[Start] No encuentro el indice de assets: " + index.getAbsolutePath());
            System.err.println("[Start] Abre Minecraft 1.8.9 una vez en el launcher, o define -Dmcp.assetsDir=<ruta>.");
        }

        game.addAll(Arrays.asList(args));
        Main.main(game.toArray(new String[0]));
    }

    private static void addDefault(List<String> target, String[] userArgs, String option, String value) {
        for (String arg : userArgs) {
            if (arg.equals(option)) {
                return;
            }
        }
        target.add(option);
        target.add(value);
    }

    private static String resolveAssetsDir() {
        String custom = System.getProperty("mcp.assetsDir");
        if (custom != null && !custom.trim().isEmpty()) {
            return new File(custom).getAbsolutePath();
        }

        String os = System.getProperty("os.name").toLowerCase();
        String home = System.getProperty("user.home");
        File base;
        if (os.contains("win")) {
            String appData = System.getenv("APPDATA");
            base = new File(appData != null ? appData : home + File.separator + "AppData" + File.separator + "Roaming", ".minecraft");
        } else if (os.contains("mac")) {
            base = new File(home, "Library/Application Support/minecraft");
        } else {
            base = new File(home, ".minecraft");
        }
        return new File(base, "assets").getAbsolutePath();
    }
}
