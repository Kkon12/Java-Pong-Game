package hr.algebra.pong.xml;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;
 //servis za citanje //pisanje xml.a
public class GameConfigDomService {

    // Pisemo u normalan folder u rootu -> package config->game-config.xml je routa
    // Trennutno: Pong/config/game-config.xml
    private static final String CONFIG_DIR = "config";
    private static final String CONFIG_FILE = "game-config.xml";

    public File getConfigFile() {
        File dir = new File(CONFIG_DIR);
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, CONFIG_FILE);
    }

    public void save(GameConfig config) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(false);

        DocumentBuilder db = dbf.newDocumentBuilder();
        Document doc = db.newDocument();

        Element root = doc.createElement("gameConfig");
        doc.appendChild(root);

        appendText(doc, root, "hostName", config.getHostName());
        appendText(doc, root, "playerOneServerPort", String.valueOf(config.getPlayerOneServerPort()));
        appendText(doc, root, "playerTwoServerPort", String.valueOf(config.getPlayerTwoServerPort()));
        appendText(doc, root, "rmiPort", String.valueOf(config.getRmiPort()));
        appendText(doc, root, "networkPollMs", String.valueOf(config.getNetworkPollMs()));

        TransformerFactory tf = TransformerFactory.newInstance();
        Transformer transformer = tf.newTransformer();

        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");

        File file = getConfigFile();
        transformer.transform(new DOMSource(doc), new StreamResult(file));
    }

    public GameConfig load() throws Exception {
        File file = getConfigFile();
        if (!file.exists()) {
            throw new IllegalStateException("Config file does not exist: " + file.getAbsolutePath());
        }

        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(false);

        DocumentBuilder db = dbf.newDocumentBuilder();
        Document doc = db.parse(file);
        doc.getDocumentElement().normalize();

        Element root = doc.getDocumentElement();
        if (root == null || !"gameConfig".equals(root.getNodeName())) {
            throw new IllegalStateException("Invalid XML root element. Expected <gameConfig>.");
        }

        GameConfig cfg = new GameConfig();
        cfg.setHostName(getText(root, "hostName"));
        cfg.setPlayerOneServerPort(parseInt(getText(root, "playerOneServerPort"), 8001));
        cfg.setPlayerTwoServerPort(parseInt(getText(root, "playerTwoServerPort"), 8002));
        cfg.setRmiPort(parseInt(getText(root, "rmiPort"), 1099));
        cfg.setNetworkPollMs(parseInt(getText(root, "networkPollMs"), 33));

        return cfg;
    }

    private static void appendText(Document doc, Element parent, String tag, String value) {
        Element el = doc.createElement(tag);
        el.appendChild(doc.createTextNode(value == null ? "" : value));
        parent.appendChild(el);
    }

    private static String getText(Element parent, String tag) {
        var list = parent.getElementsByTagName(tag);
        if (list == null || list.getLength() == 0) return "";
        var node = list.item(0);
        return node == null ? "" : node.getTextContent();
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception ignored) {
            return fallback;
        }
    }
}
