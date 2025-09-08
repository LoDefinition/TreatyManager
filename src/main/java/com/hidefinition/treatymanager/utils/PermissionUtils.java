package com.hidefinition.treatymanager.utils;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class PermissionUtils {
    
    public static boolean hasPermission(CommandSender sender, String permission) {
        if (sender.hasPermission("treatymanager.*") || sender.hasPermission("treatymanager.admin")) {
            return true;
        }
        return sender.hasPermission(permission);
    }
    
    public static boolean canCreateCoalition(CommandSender sender) {
        return hasPermission(sender, "treatymanager.coalition.create");
    }
    
    public static boolean canDisbandCoalition(CommandSender sender) {
        return hasPermission(sender, "treatymanager.coalition.disband");
    }
    
    public static boolean canInviteToCoalition(CommandSender sender) {
        return hasPermission(sender, "treatymanager.coalition.invite");
    }
    
    public static boolean canKickFromCoalition(CommandSender sender) {
        return hasPermission(sender, "treatymanager.coalition.kick");
    }
    
    public static boolean canLeaveCoalition(CommandSender sender) {
        return hasPermission(sender, "treatymanager.coalition.leave");
    }
    
    public static boolean canCreateTreaty(CommandSender sender) {
        return hasPermission(sender, "treatymanager.treaty.create");
    }
    
    public static boolean canProposeTreaty(CommandSender sender) {
        return hasPermission(sender, "treatymanager.treaty.propose");
    }
    
    public static boolean canAcceptTreaty(CommandSender sender) {
        return hasPermission(sender, "treatymanager.treaty.accept");
    }
    
    public static boolean canDeclineTreaty(CommandSender sender) {
        return hasPermission(sender, "treatymanager.treaty.decline");
    }
    
    public static boolean canRevokeTreaty(CommandSender sender) {
        return hasPermission(sender, "treatymanager.treaty.revoke");
    }
    
    public static boolean canViewTreaties(CommandSender sender) {
        return hasPermission(sender, "treatymanager.view");
    }
    
    public static boolean canUseTreatyManager(CommandSender sender) {
        return hasPermission(sender, "treatymanager.use");
    }
    
    public static boolean isAdmin(CommandSender sender) {
        return hasPermission(sender, "treatymanager.admin");
    }
    
    public static void sendNoPermissionMessage(CommandSender sender, String action) {
        MessageUtils.sendError(sender, "You don't have permission to " + action + "!");
    }
    
    public static void sendPlayerOnlyMessage(CommandSender sender) {
        MessageUtils.sendError(sender, "This command can only be used by players!");
    }
}