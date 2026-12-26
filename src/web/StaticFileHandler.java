package web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.nio.file.*;
import static web.HttpUtils.*;

/** Menyajikan file HTML, CSS dan JavaScript dari direktori public. */
public final class StaticFileHandler implements HttpHandler {
    private final Path root;

    public StaticFileHandler(Path root) {
        this.root = root;
    }

    @Override
    public void handle(HttpExchange e)throws IOException {
        if(!get(e))return;
        String path=e.getRequestURI().getPath();
        String[] allowed={"/","/index.html","/style.css","/app.js","/contoh-dataset.csv"};
        boolean ok=false;for(String a:allowed)if(a.equals(path))ok=true;
        if(!ok){json(e,404,"{\"error\":\"Halaman tidak ditemukan.\"}");return;}
        String file=path.equals("/")?"index.html":path.substring(1);
        String type=file.endsWith(".css")?"text/css":file.endsWith(".js")?"text/javascript":file.endsWith(".csv")?"text/csv":"text/html";
        send(e,200,type+"; charset=utf-8",Files.readAllBytes(root.resolve("public").resolve(file)));
    }
}
