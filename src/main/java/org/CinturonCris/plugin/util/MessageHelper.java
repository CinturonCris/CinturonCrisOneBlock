package org.CinturonCris.plugin.util;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandSender;
import java.awt.Color;

public class MessageHelper {
    
    /**
     * Convierte un color hexadecimal del JSON (String sin #) a Color
     */
    private static Color hexToColor(String hex) {
        try {
            String clean = hex.replace("#", "");
            if (clean.length() == 6) {
                int r = Integer.parseInt(clean.substring(0, 2), 16);
                int g = Integer.parseInt(clean.substring(2, 4), 16);
                int b = Integer.parseInt(clean.substring(4, 6), 16);
                return new Color(r, g, b);
            }
            return Color.WHITE;
        } catch (NumberFormatException e) {
            return Color.WHITE;
        }
    }

    /**
     * Crea un mensaje con el prefijo [CinturonCris] en morado y el mensaje en color info (blanco)
     * @param message El mensaje original
     * @return Message con prefijo en morado y mensaje en blanco
     */
    public static Message withPrefix(String message) {
        MessageConfig msgConfig = MessageConfig.getInstance();
        String prefixText = msgConfig.getPrefixText();
        Color prefixColor = hexToColor(msgConfig.getPrefixTextColorHex());
        Color bracketColor = hexToColor(msgConfig.getPrefixBracketColorHex());
        Color messageColor = hexToColor(msgConfig.getInfoColorHex());
        
        // Crear mensaje usando Message.insert() para componentes con diferentes colores
        Message root = Message.empty();
        root.insert(Message.raw("[").color(bracketColor));
        root.insert(Message.raw(prefixText).color(prefixColor).bold(true));
        root.insert(Message.raw("] ").color(bracketColor));
        root.insert(Message.raw(message).color(messageColor));
        return root;
    }
    
    /**
     * Envía un mensaje con prefijo [CinturonCris] en morado y el mensaje en color info
     */
    public static void sendWithPrefix(CommandSender sender, String message) {
        sender.sendMessage(withPrefix(message));
    }
    
    /**
     * Crea un mensaje de error con el prefijo [CinturonCris] en morado
     * @param message El mensaje de error
     * @return Message con prefijo en morado y mensaje en color de error
     */
    public static Message error(String message) {
        MessageConfig msgConfig = MessageConfig.getInstance();
        String prefixText = msgConfig.getPrefixText();
        Color prefixColor = hexToColor(msgConfig.getPrefixTextColorHex());
        Color bracketColor = hexToColor(msgConfig.getPrefixBracketColorHex());
        Color errorColor = hexToColor(msgConfig.getErrorColorHex());
        
        Message root = Message.empty();
        root.insert(Message.raw("[").color(bracketColor));
        root.insert(Message.raw(prefixText).color(prefixColor).bold(true));
        root.insert(Message.raw("] ").color(bracketColor));
        root.insert(Message.raw(message).color(errorColor));
        return root;
    }
    
    /**
     * Envía un mensaje de error con prefijo [CinturonCris] en morado
     */
    public static void sendError(CommandSender sender, String message) {
        sender.sendMessage(error(message));
    }
    
    /**
     * Crea un mensaje de éxito con el prefijo [CinturonCris] en morado
     * @param message El mensaje de éxito
     * @return Message con prefijo en morado y mensaje en color de éxito
     */
    public static Message success(String message) {
        MessageConfig msgConfig = MessageConfig.getInstance();
        String prefixText = msgConfig.getPrefixText();
        Color prefixColor = hexToColor(msgConfig.getPrefixTextColorHex());
        Color bracketColor = hexToColor(msgConfig.getPrefixBracketColorHex());
        Color successColor = hexToColor(msgConfig.getSuccessColorHex());
        
        Message root = Message.empty();
        root.insert(Message.raw("[").color(bracketColor));
        root.insert(Message.raw(prefixText).color(prefixColor).bold(true));
        root.insert(Message.raw("] ").color(bracketColor));
        root.insert(Message.raw(message).color(successColor));
        return root;
    }
    
    /**
     * Envía un mensaje de éxito con prefijo [CinturonCris] en morado
     */
    public static void sendSuccess(CommandSender sender, String message) {
        sender.sendMessage(success(message));
    }
    
    /**
     * Crea un mensaje de advertencia con el prefijo [CinturonCris] en morado
     * @param message El mensaje de advertencia
     * @return Message con prefijo en morado y mensaje en color de advertencia
     */
    public static Message warning(String message) {
        MessageConfig msgConfig = MessageConfig.getInstance();
        String prefixText = msgConfig.getPrefixText();
        Color prefixColor = hexToColor(msgConfig.getPrefixTextColorHex());
        Color bracketColor = hexToColor(msgConfig.getPrefixBracketColorHex());
        Color warningColor = hexToColor(msgConfig.getWarningColorHex());
        
        Message root = Message.empty();
        root.insert(Message.raw("[").color(bracketColor));
        root.insert(Message.raw(prefixText).color(prefixColor).bold(true));
        root.insert(Message.raw("] ").color(bracketColor));
        root.insert(Message.raw(message).color(warningColor));
        return root;
    }
    
    /**
     * Envía un mensaje de advertencia con prefijo [CinturonCris] en morado
     */
    public static void sendWarning(CommandSender sender, String message) {
        sender.sendMessage(warning(message));
    }
}
