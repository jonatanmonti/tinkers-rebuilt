package slimeknights.mantle.command.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.apache.commons.lang3.text.WordUtils;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.client.book.BookLoader;
import slimeknights.mantle.client.book.data.BookData;
import slimeknights.mantle.client.screen.book.BookScreen;
import slimeknights.mantle.command.GeneratePackHelper;
import slimeknights.mantle.platform.client.gui.GuiGraphics;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Screen saving the pages of some books as images.
 * The game can only draw the interface to the window, so each page is drawn in it twice, over black and over white, which is enough to know the transparency.
 * Pages larger than the window are made from many pieces.
 */
public class BookExportScreen extends Screen {
  private static final int WIDTH = BookScreen.PAGE_WIDTH_UNSCALED * 2;
  private static final int HEIGHT = BookScreen.PAGE_HEIGHT_UNSCALED;
  private static final int BLACK = 0xFF000000;
  private static final int WHITE = 0xFFFFFFFF;

  /** Gets the name used by the website for a book */
  public interface KeyProvider {
    String getKey(Identifier book);
  }

  private final List<Identifier> books;
  private final int scale;
  /** If null, no HTML is made */
  @Nullable
  private final KeyProvider key;

  /** Index of the current book */
  private int index = -1;
  private BookScreen screen;
  private String title;
  private String modName;
  private Path imageFolder;
  private Path htmlFolder;

  /** Pixels of the current page */
  private int[] pixels;
  /** Position of the current piece in the page, in pixels */
  private int pieceX, pieceY;
  /** Size of a full piece, in pixels */
  private int pieceWidth, pieceHeight;
  /** Size of the window when the piece was drawn */
  private int windowWidth, windowHeight;
  private Step step = Step.NEXT_BOOK;
  @Nullable
  private NativeImage black;
  private boolean finished = false;

  private enum Step { NEXT_BOOK, RESIZED, DRAW_BLACK, SAVE_BLACK, DRAW_WHITE, SAVE_WHITE, WAIT }

  public BookExportScreen(List<Identifier> books, int scale, @Nullable KeyProvider key) {
    super(Component.literal("Book"));
    this.books = books;
    this.scale = scale;
    this.key = key;
  }

  /** Version with only characters valid in an argument */
  private static String version() {
    return SharedConstants.getCurrentVersion().name();
  }

  /** Default name for a book in the website */
  static String defaultKey(Identifier book) {
    return book.getPath() + '_' + version();
  }


  /* Screen */

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  @Override
  public void removed() {
    super.removed();
    if (black != null) {
      black.close();
      black = null;
    }
    finished = true;
    // go back to the size in the options
    Minecraft minecraft = Minecraft.getInstance();
    minecraft.schedule(minecraft::resizeGui);
  }

  @Override
  public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
    if (finished) {
      return;
    }
    try {
      update(new GuiGraphics(graphics));
    } catch (Exception e) {
      Mantle.logger.error("Failed to export book {}", index >= 0 && index < books.size() ? books.get(index) : "", e);
      finish(Component.translatable("command.mantle.book.export.error_generic").withStyle(ChatFormatting.RED));
    }
  }

  /** Closes the screen, telling the result */
  private void finish(Component message) {
    finished = true;
    Minecraft minecraft = Minecraft.getInstance();
    minecraft.gui.hud.getChat().addClientSystemMessage(message);
    minecraft.schedule(() -> {
      if (minecraft.gui.screen() == this) {
        minecraft.gui.setScreen(null);
      }
    });
  }

  /** Runs a step each frame. The images are taken a frame later, as at this point the window still has the previous one */
  private void update(GuiGraphics graphics) throws IOException {
    Minecraft minecraft = Minecraft.getInstance();
    if (step == Step.RESIZED) {
      step = Step.DRAW_BLACK;
    }
    if (step == Step.NEXT_BOOK && !nextBook()) {
      return;
    }
    Window window = minecraft.getWindow();
    // the window changed, so the last thing drawn is not useful
    if ((step == Step.SAVE_BLACK || step == Step.SAVE_WHITE) && (window.getWidth() != windowWidth || window.getHeight() != windowHeight)) {
      startPage();
    }
    if (step == Step.SAVE_BLACK || step == Step.SAVE_WHITE) {
      boolean isBlack = step == Step.SAVE_BLACK;
      step = Step.WAIT;
      Screenshot.takeScreenshot(minecraft.gameRenderer.mainRenderTarget(), image -> {
        if (finished) {
          image.close();
        } else if (isBlack) {
          black = image;
          step = Step.DRAW_WHITE;
        } else {
          try (image) {
            savePiece(Objects.requireNonNull(black), image);
          }
        }
      });
    }
    // something has to be drawn while the game brings the image, else the world is seen
    draw(graphics, window, step == Step.DRAW_WHITE ? WHITE : BLACK);
    if (step == Step.DRAW_BLACK) {
      step = Step.SAVE_BLACK;
    } else if (step == Step.DRAW_WHITE) {
      step = Step.SAVE_WHITE;
    }
  }

  /** Draws the current piece */
  private void draw(GuiGraphics graphics, Window window, int background) {
    Minecraft minecraft = Minecraft.getInstance();
    minecraft.gui.toastManager().clear();
    graphics.fill(0, 0, window.getGuiScaledWidth(), window.getGuiScaledHeight(), background);
    graphics.pose().pushPose();
    graphics.pose().translate(-pieceX / scale, -pieceY / scale, 0);
    screen.renderPages(graphics, 0, 0, 0);
    graphics.pose().popPose();
    GuiGraphics.setShaderColor(-1);
  }


  /* Steps */

  /** Starts the next book, returns false if it was the last */
  private boolean nextBook() throws IOException {
    index++;
    if (index >= books.size()) {
      // nothing was exported only if there were no books, which the command prevents
      Component images = GeneratePackHelper.getClientOutputComponent(imageFolder);
      finish(key == null ? Component.translatable("command.mantle.book.export.success", images)
        : Component.translatable("command.mantle.book.export.html.success", images, GeneratePackHelper.getClientOutputComponent(htmlFolder)));
      return false;
    }
    Identifier id = books.get(index);
    BookData book = Objects.requireNonNull(BookLoader.getBook(id));
    Path game = Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize();
    imageFolder = game.resolve(Screenshot.SCREENSHOT_DIR).resolve("mantle_book").resolve(id.getNamespace()).resolve(id.getPath());
    Files.createDirectories(imageFolder);
    if (key != null) {
      htmlFolder = game.resolve("mantle_book").resolve(id.getNamespace()).resolve(id.getPath().replace('_', '-'));
      Files.createDirectories(htmlFolder);
    }

    book.load();
    screen = new BookScreen(Component.literal("Book"), book, "", null, null);
    screen.init(WIDTH, HEIGHT);
    screen.drawArrows = false;
    screen.mouseInput = false;
    screen.enableAnimations = false;

    // title goes export title -> regular title -> path
    title = book.appearance.exportTitle;
    if (title.isEmpty()) {
      title = book.appearance.title;
    }
    if (title.isEmpty()) {
      title = WordUtils.capitalize(id.getPath().replace('_', ' '));
    }
    modName = FabricLoader.getInstance().getModContainer(id.getNamespace()).map(mod -> mod.getMetadata().getName()).orElse(id.getNamespace());
    startPage();
    return true;
  }

  /** Starts the current page from the first piece */
  private void startPage() {
    // the text is in the HTML, so the images do not need it
    screen.drawText = key == null || screen.getPage_() < 0;
    screen.tick();
    pixels = new int[WIDTH * scale * HEIGHT * scale];
    Window window = Minecraft.getInstance().getWindow();
    // the current frame still uses the old scale, so its of no use
    boolean resized = window.getGuiScale() != scale;
    window.setGuiScale(scale);
    windowWidth = window.getWidth();
    windowHeight = window.getHeight();
    // the start of a piece must be a whole number after the scale
    pieceWidth = Math.max(1, windowWidth / scale) * scale;
    pieceHeight = Math.max(1, windowHeight / scale) * scale;
    pieceX = 0;
    pieceY = 0;
    if (black != null) {
      black.close();
      black = null;
    }
    step = resized ? Step.RESIZED : Step.DRAW_BLACK;
  }

  /** Adds the piece to the page, then goes for the next one */
  private void savePiece(NativeImage black, NativeImage white) {
    int width = Math.min(pieceWidth, WIDTH * scale - pieceX);
    int height = Math.min(pieceHeight, HEIGHT * scale - pieceY);
    if (black.getWidth() < width || black.getHeight() < height || white.getWidth() < width || white.getHeight() < height) {
      startPage();
      return;
    }
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        pixels[pieceX + x + (pieceY + y) * WIDTH * scale] = unmix(black.getPixel(x, y), white.getPixel(x, y));
      }
    }
    black.close();
    this.black = null;
    pieceX += pieceWidth;
    if (pieceX >= WIDTH * scale) {
      pieceX = 0;
      pieceY += pieceHeight;
    }
    if (pieceY < HEIGHT * scale) {
      step = Step.DRAW_BLACK;
      return;
    }
    try {
      savePage();
      if (screen.nextPage()) {
        startPage();
      } else {
        step = Step.NEXT_BOOK;
      }
    } catch (IOException e) {
      Mantle.logger.error("Failed to save page {} of {}", screen.getPage_(), books.get(index), e);
      finish(Component.translatable("command.mantle.book.export.error_io", imageFolder.toString()).withStyle(ChatFormatting.RED));
    }
  }

  /** Finds the color which gives both results when it is drawn over black and over white */
  static int unmix(int black, int white) {
    int alpha = 0;
    for (int shift = 0; shift <= 16; shift += 8) {
      alpha = Math.max(alpha, 255 - ((white >> shift & 255) - (black >> shift & 255)));
    }
    alpha = Math.min(alpha, 255);
    if (alpha <= 0) {
      return 0;
    }
    int color = alpha << 24;
    for (int shift = 0; shift <= 16; shift += 8) {
      color |= Math.min(255, ((black >> shift & 255) * 255 + alpha / 2) / alpha) << shift;
    }
    return color;
  }

  /** Writes the files for the current page */
  private void savePage() throws IOException {
    int page = screen.getPage_();
    boolean cover = page < 0;
    // the cover is half the width
    int start = cover ? WIDTH * scale / 4 : 0;
    int width = cover ? WIDTH * scale / 2 : WIDTH * scale;
    try (NativeImage image = new NativeImage(width, HEIGHT * scale, false)) {
      for (int y = 0; y < image.getHeight(); y++) {
        for (int x = 0; x < width; x++) {
          image.setPixel(x, y, pixels[start + x + y * WIDTH * scale]);
        }
      }
      image.writeToFile(imageFolder.resolve((cover ? "cover" : (key == null ? "page_" : "clean_") + page) + ".png"));
    }
    if (key != null) {
      String bookKey = key.getKey(books.get(index));
      if (cover) {
        Files.writeString(htmlFolder.resolve("index.html"), screen.coverToHtml(bookKey, title, version(), modName));
        Files.writeString(htmlFolder.resolve("gallery.html"), galleryToHtml(bookKey));
      } else {
        Files.writeString(htmlFolder.resolve("page-" + page + ".html"), screen.pageToHtml(bookKey, title, version(), modName));
      }
    }
  }

  /** Creates the gallery HTML page */
  private String galleryToHtml(String bookKey) {
    return "---\n" +
      "layout: book-gallery\n" +
      "title: " + title + " (" + version() + ") - Gallery\n" +
      "breadcrumb: Gallery\n" +
      "description: Gallery of all pages for " + title + " from " + modName + " in Minecraft " + version() + ".\n" +
      "book: " + bookKey + '\n' +
      "link_prefix: ../\n" +
      "link_suffix: /gallery\n" +
      "---\n\n";
  }
}
