package slimeknights.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.client.book.BookLoader;
import slimeknights.mantle.client.book.data.BookData;
import slimeknights.mantle.client.book.data.content.ContentError;
import slimeknights.mantle.client.book.data.element.TextData;
import slimeknights.mantle.client.screen.book.BookScreen;
import slimeknights.mantle.client.screen.book.TextDataRenderer;
import slimeknights.mantle.client.screen.book.element.BookElement;
import slimeknights.mantle.client.screen.book.element.SizedBookElement;
import slimeknights.mantle.client.screen.book.element.TextElement;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Checks the texts and the books in each of the languages we have completed */
class LanguageTests {
  private static final String[] LANGUAGES = System.getenv().getOrDefault("TC_IDIOMAS", "es_ar,es_es,es_mx,es_cl,pt_br").split(",");

  /** Changes the language like the options screen does */
  static void select(ClientGameTestContext context, String language) {
    boolean[] done = new boolean[1];
    context.runOnClient(client -> {
      client.options.languageCode = language;
      client.getLanguageManager().setSelected(language);
      client.reloadResourcePacks().thenRun(() -> done[0] = true);
    });
    context.waitFor(client -> done[0] && client.gui.overlay() == null, 6000);
    context.waitTicks(5);
  }

  private static JsonObject json(Minecraft client, String namespace, String language) {
    try (Reader reader = client.getResourceManager().getResourceOrThrow(Identifier.fromNamespaceAndPath(namespace, "lang/" + language + ".json")).openAsReader()) {
      return JsonParser.parseReader(reader).getAsJsonObject();
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  private static final Object[] ARGS = {"1", "2", "3", "4", "5", "6"};

  /** Finds out which of the ways to fill the text work */
  private static String formats(String key) {
    String component = Component.translatable(key, ARGS).getString();
    boolean raw = component.equals(Language.getInstance().getOrDefault(key)) && component.contains("%");
    // the books and some screens use this one, with numbers or texts
    String numbers = I18n.get(key, 1, 2, 3, 4, 5, 6), texts = I18n.get(key, ARGS);
    return raw + " " + numbers.startsWith("Format error") + " " + texts.startsWith("Format error");
  }

  static void run(ClientGameTestContext context) {
    TestSingleplayerContext game = context.worldBuilder().create();
    game.getServer().runOnServer(server -> server.getPlayerList().op(server.getPlayerList().getPlayers().getFirst().nameAndId()));
    context.waitTicks(5);
    export(context, game, "en_us");
    Map<String,String> english = context.computeOnClient(client -> formats(client));
    Map<String,Integer> before = context.computeOnClient(LanguageTests::books);
    before.forEach((page, size) -> EverythingTests.say("ingles no entra " + page + " por " + size));
    for (String language : LANGUAGES) {
      select(context, language);
      context.runOnClient(client -> {
        Map<String,String> formats = formats(client);
        for (String namespace : List.of("tconstruct", "mantle")) {
          JsonObject en = json(client, namespace, "en_us"), own = json(client, namespace, language);
          for (String key : en.keySet()) {
            String text = Language.getInstance().getOrDefault(key);
            String error = !own.has(key) ? "falta" : !text.equals(own.get(key).getAsString().replaceAll("%(\\d+\\$)?[\\d.]*[df]", "%$1s")) ? "el juego muestra " + text : !key.startsWith("material.") && !formats.get(key).equals(english.get(key)) ? "no se completa igual que en ingles: " + text : text.isBlank() != en.get(key).getAsString().isBlank() ? "vacio" : null;
            EverythingTests.result("textos " + language, key, error);
          }
        }
        books(client).forEach((page, size) -> {
          if (size > before.getOrDefault(page, 0)) EverythingTests.say("no entra " + language + " " + page + " por " + size);
        });
      });
      export(context, game, language);
    }
    game.close();
    EverythingTests.finish();
  }

  /** Saves the images of all the pages */
  private static void export(ClientGameTestContext context, TestSingleplayerContext game, String language) {
    // the images of all the pages
    Path images = context.computeOnClient(client -> client.gameDirectory.toPath().toAbsolutePath().normalize().resolve("screenshots/mantle_book"));
    if (System.getenv("TC_SIN_FOTOS") != null) return;
    CommandTests.delete(images);
    new CommandTests(context, game).export("mantle book export_images tconstruct", 24000);
    Path target = images.resolveSibling("libros_" + language);
    CommandTests.delete(target);
    try {
      Files.move(images, target);
    } catch (IOException e) {
      EverythingTests.say(e.toString());
    }
  }

  private static Map<String,String> formats(Minecraft client) {
    Map<String,String> map = new TreeMap<>();
    for (String namespace : List.of("tconstruct", "mantle")) json(client, namespace, "en_us").keySet().forEach(key -> map.put(key, formats(key)));
    return map;
  }

  /** Finds the texts which go over what is below them or out of the page */
  private static Map<String,Integer> books(Minecraft client) {
    Map<String,Integer> problems = new TreeMap<>();
    int[] count = new int[1];
    for (Identifier id : BookLoader.getAllBooks()) {
      if (!id.getNamespace().equals("tconstruct")) continue;
      BookData book = BookLoader.getBook(id);
      book.load();
      BookScreen screen = new BookScreen(Component.literal("Book"), book, "", null, null);
      screen.init(BookScreen.PAGE_WIDTH_UNSCALED * 2, BookScreen.PAGE_HEIGHT_UNSCALED);
      for (var section : book.getVisibleSections(null)) for (var page : section.pages) {
        if (page.content instanceof ContentError) EverythingTests.result("paginas", id.getPath() + " " + section.name + "." + page.name, "pagina de error");
      }
      for (int spread = 0; spread < book.getFullPageCount(null); spread++) {
        screen._setPage(spread);
        for (int side = 0; side < 2; side++) {
          count[0]++;
          List<BookElement> elements = screen.getElements(side);
          int number = 0;
          for (BookElement element : elements) {
            if (!(element instanceof TextElement text)) continue;
            number++;
            for (TextData data : text.text) {
              if (data == null || data.text == null) continue;
              String shown = TextDataRenderer.translateString(data.text);
              if (shown.contains("Format error") || shown.matches("(?s).*\\b(tconstruct|mantle)\\.[a-z_]+\\..*|(material|modifier|item|block|gui|stat|fluid)\\.tconstruct\\..*")) {
                EverythingTests.result("paginas", id.getPath() + " hoja " + spread, shown);
              }
            }
            int bottom = text.y + height(text, screen.getFontRenderer());
            int limit = BookScreen.PAGE_HEIGHT;
            for (BookElement other : elements) {
              // starts below this text and shares some of its width
              if (other != text && other instanceof SizedBookElement below && below.y > text.y && below.x < text.x + text.width && text.x < below.x + below.width) limit = Math.min(limit, below.y);
            }
            int over = Math.max(bottom - limit, 0);
            if (over > 1) problems.put(id.getPath() + " hoja " + spread + (side == 0 ? " izquierda" : " derecha") + " texto " + number, over);
            if (over > 1) EverythingTests.say("detalle " + client.options.languageCode + " " + id.getPath() + " " + spread + (side == 0 ? "i" : "d") + " por " + over + " y=" + text.y + " alto=" + (bottom - text.y) + " caja=" + text.width + "x" + text.height + " limite=" + limit + " " + java.util.Arrays.stream(text.text).filter(d -> d != null).map(d -> d.text == null ? "" : d.text).collect(java.util.stream.Collectors.joining("/")).replace('\n', ' '));
          }
        }
      }
    }
    EverythingTests.say("paginas medidas " + count[0]);
    return problems;
  }

  /** Same steps as the renderer, without the limit */
  private static int height(TextElement element, Font font) {
    float x = 0, y = 0, last = 1;
    boolean any = false;
    for (TextData data : element.text) {
      if (data == null) continue;
      if (data.text == null || data.text.isEmpty()) {
        if (data.linebreak) {
          x = 0;
          y += font.lineHeight;
        }
        continue;
      }
      if (data.paragraph) {
        x = 0;
        y += font.lineHeight * 2 * last;
      }
      last = data.scale;
      any = true;
      String[] lines = TextDataRenderer.cropStringBySize(TextDataRenderer.translateString(data.text), "", element.width, 30000, (int)(element.width - x), font, data.scale);
      if (lines.length > 1) x = 0;
      y += (lines.length - 1) * font.lineHeight;
      x += font.width(lines[lines.length - 1]) * data.scale;
      if (data.linebreak || x >= element.width) {
        x = 0;
        y += font.lineHeight * data.scale;
      }
    }
    return any ? (int)(y + (x > 0 ? font.lineHeight * last : 0)) : 0;
  }
}
