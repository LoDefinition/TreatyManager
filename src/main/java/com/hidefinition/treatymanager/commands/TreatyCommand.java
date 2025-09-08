package com.hidefinition.treatymanager.commands;

import com.hidefinition.treatymanager.TreatyManagerPlugin;
import com.hidefinition.treatymanager.models.Coalition;
import com.hidefinition.treatymanager.models.Treaty;
import com.hidefinition.treatymanager.utils.MessageUtils;
import com.hidefinition.treatymanager.utils.PermissionUtils;
import com.hidefinition.treatymanager.utils.ValidationUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class TreatyCommand implements CommandExecutor, TabCompleter {
    
    private final TreatyManagerPlugin plugin;
    
    public TreatyCommand(TreatyManagerPlugin plugin) {
        this.plugin = plugin;
    }
    
    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, 
                           @NotNull String label, @NotNull String[] args) {
        
        if (!PermissionUtils.canUseTreatyManager(sender)) {
            PermissionUtils.sendNoPermissionMessage(sender, "use treaty manager");
            return true;
        }
        
        if (args.length == 0) {
            sendHelpMessage(sender);
            return true;
        }
        
        String subcommand = args[0].toLowerCase();
        
        return switch (subcommand) {
            case "propose" -> handlePropose(sender, args);
            case "accept" -> handleAccept(sender, args);
            case "decline" -> handleDecline(sender, args);
            case "revoke" -> handleRevoke(sender, args);
            case "info" -> handleInfo(sender, args);
            case "list" -> handleList(sender, args);
            case "book" -> handleBook(sender, args);
            case "addterm" -> handleAddTerm(sender, args);
            case "removeterm" -> handleRemoveTerm(sender, args);
            case "help" -> { sendHelpMessage(sender); yield true; }
            default -> { sendHelpMessage(sender); yield true; }
        };
    }
    
    private boolean handlePropose(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        if (!PermissionUtils.canProposeTreaty(sender)) {
            PermissionUtils.sendNoPermissionMessage(sender, "propose treaties");
            return true;
        }
        
        if (args.length < 3) {
            MessageUtils.sendError(sender, "Usage: /treaty propose <coalition> <treaty-name>");
            return true;
        }
        
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (playerCoalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        if (!playerCoalition.hasPermission(player.getUniqueId())) {
            MessageUtils.sendError(sender, "You don't have permission to propose treaties!");
            return true;
        }
        
        String targetCoalitionName = args[1];
        Coalition targetCoalition = plugin.getCoalitionManager().findCoalitionByName(targetCoalitionName);
        if (targetCoalition == null) {
            MessageUtils.sendError(sender, "Coalition not found: " + targetCoalitionName);
            return true;
        }
        
        if (playerCoalition.getId().equals(targetCoalition.getId())) {
            MessageUtils.sendError(sender, "You cannot propose a treaty with your own coalition!");
            return true;
        }
        
        String treatyName = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        
        if (!ValidationUtils.isValidTreatyName(treatyName)) {
            MessageUtils.sendError(sender, "Invalid treaty name! Use 3-32 alphanumeric characters only.");
            return true;
        }
        
        Collection<Treaty> existingTreaties = plugin.getTreatyManager().getCoalitionTreaties(playerCoalition.getId());
        if (existingTreaties.size() >= plugin.getConfigManager().getMaxTreatiesPerCoalition()) {
            MessageUtils.sendError(sender, "You have reached the maximum number of treaties!");
            return true;
        }
        
        if (plugin.getTreatyManager().proposeTreaty(treatyName, playerCoalition.getId(), 
                targetCoalition.getId(), player.getUniqueId())) {
            MessageUtils.sendSuccess(sender, "📜 Treaty §f" + MessageUtils.formatTreatyName(treatyName) + 
                " §aproposed to §f" + MessageUtils.formatCoalitionName(targetCoalition.getName()) + "§a!");
        } else {
            MessageUtils.sendError(sender, "Failed to propose treaty!");
        }
        
        return true;
    }
    
    private boolean handleAccept(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        if (!PermissionUtils.canAcceptTreaty(sender)) {
            PermissionUtils.sendNoPermissionMessage(sender, "accept treaties");
            return true;
        }
        
        if (args.length < 2) {
            MessageUtils.sendError(sender, "Usage: /treaty accept <treaty-name>");
            return true;
        }
        
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (playerCoalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        if (!playerCoalition.hasPermission(player.getUniqueId())) {
            MessageUtils.sendError(sender, "You don't have permission to accept treaties!");
            return true;
        }
        
        String treatyName = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        Treaty treaty = findTreatyByName(treatyName, playerCoalition.getId());
        
        if (treaty == null) {
            MessageUtils.sendError(sender, "Treaty not found: " + treatyName);
            return true;
        }
        
        if (treaty.getStatus() != Treaty.TreatyStatus.PROPOSED) {
            MessageUtils.sendError(sender, "This treaty is not awaiting acceptance!");
            return true;
        }
        
        if (!treaty.getTargetCoalitionId().equals(playerCoalition.getId())) {
            MessageUtils.sendError(sender, "You cannot accept this treaty!");
            return true;
        }
        
        if (plugin.getTreatyManager().acceptTreaty(treaty.getId(), player.getUniqueId())) {
            MessageUtils.sendSuccess(sender, "✅ Treaty §f" + MessageUtils.formatTreatyName(treatyName) + " §aaccepted!");
        } else {
            MessageUtils.sendError(sender, "Failed to accept treaty!");
        }
        
        return true;
    }
    
    private boolean handleDecline(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        if (!PermissionUtils.canDeclineTreaty(sender)) {
            PermissionUtils.sendNoPermissionMessage(sender, "decline treaties");
            return true;
        }
        
        if (args.length < 2) {
            MessageUtils.sendError(sender, "Usage: /treaty decline <treaty-name>");
            return true;
        }
        
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (playerCoalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        String treatyName = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        Treaty treaty = findTreatyByName(treatyName, playerCoalition.getId());
        
        if (treaty == null) {
            MessageUtils.sendError(sender, "Treaty not found: " + treatyName);
            return true;
        }
        
        if (plugin.getTreatyManager().declineTreaty(treaty.getId(), player.getUniqueId())) {
            MessageUtils.sendSuccess(sender, "❌ Treaty §f" + MessageUtils.formatTreatyName(treatyName) + " §cdeclined");
        } else {
            MessageUtils.sendError(sender, "Failed to decline treaty!");
        }
        
        return true;
    }
    
    private boolean handleRevoke(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        if (!PermissionUtils.canRevokeTreaty(sender)) {
            PermissionUtils.sendNoPermissionMessage(sender, "revoke treaties");
            return true;
        }
        
        if (args.length < 2) {
            MessageUtils.sendError(sender, "Usage: /treaty revoke <treaty-name>");
            return true;
        }
        
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (playerCoalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        String treatyName = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        Treaty treaty = findTreatyByName(treatyName, playerCoalition.getId());
        
        if (treaty == null) {
            MessageUtils.sendError(sender, "Treaty not found: " + treatyName);
            return true;
        }
        
        if (plugin.getTreatyManager().revokeTreaty(treaty.getId(), player.getUniqueId())) {
            MessageUtils.sendSuccess(sender, "⚠️ Treaty §f" + MessageUtils.formatTreatyName(treatyName) + " §crevoked");
        } else {
            MessageUtils.sendError(sender, "Failed to revoke treaty!");
        }
        
        return true;
    }
    
    private boolean handleBook(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        if (args.length < 2) {
            MessageUtils.sendError(sender, "Usage: /treaty book <treaty-name>");
            return true;
        }
        
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (playerCoalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        String treatyName = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        Treaty treaty = findTreatyByName(treatyName, playerCoalition.getId());
        
        if (treaty == null) {
            MessageUtils.sendError(sender, "Treaty not found: " + treatyName);
            return true;
        }
        
        plugin.getTreatyManager().shareTreatyAsBook(player, treaty.getId());
        return true;
    }
    
    private boolean handleAddTerm(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        if (args.length < 3) {
            MessageUtils.sendError(sender, "Usage: /treaty addterm <treaty-name> <term>");
            return true;
        }
        
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (playerCoalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        String treatyName = args[1];
        String term = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        
        if (!ValidationUtils.isValidTerm(term)) {
            MessageUtils.sendError(sender, "Invalid term! Use 5-128 characters with safe content only.");
            return true;
        }
        
        Treaty treaty = findTreatyByName(treatyName, playerCoalition.getId());
        if (treaty == null) {
            MessageUtils.sendError(sender, "Treaty not found: " + treatyName);
            return true;
        }
        
        if (plugin.getTreatyManager().addTreatyTerm(treaty.getId(), term, player.getUniqueId())) {
            MessageUtils.sendSuccess(sender, "📝 Term added to treaty §f" + MessageUtils.formatTreatyName(treatyName) + "§a!");
        } else {
            MessageUtils.sendError(sender, "Failed to add term! Treaty may be active or you lack permission.");
        }
        
        return true;
    }
    
    private boolean handleRemoveTerm(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        if (args.length < 3) {
            MessageUtils.sendError(sender, "Usage: /treaty removeterm <treaty-name> <term>");
            return true;
        }
        
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (playerCoalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        String treatyName = args[1];
        String term = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        
        Treaty treaty = findTreatyByName(treatyName, playerCoalition.getId());
        if (treaty == null) {
            MessageUtils.sendError(sender, "Treaty not found: " + treatyName);
            return true;
        }
        
        if (plugin.getTreatyManager().removeTreatyTerm(treaty.getId(), term, player.getUniqueId())) {
            MessageUtils.sendSuccess(sender, "🗑️ Term removed from treaty §f" + MessageUtils.formatTreatyName(treatyName) + "§a!");
        } else {
            MessageUtils.sendError(sender, "Failed to remove term! Treaty may be active or term not found.");
        }
        
        return true;
    }
    
    private boolean handleInfo(CommandSender sender, String[] args) {
        if (args.length < 2) {
            MessageUtils.sendError(sender, "Usage: /treaty info <treaty-name>");
            return true;
        }
        
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (playerCoalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        String treatyName = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        Treaty treaty = findTreatyByName(treatyName, playerCoalition.getId());
        
        if (treaty == null) {
            MessageUtils.sendError(sender, "Treaty not found: " + treatyName);
            return true;
        }
        
        showDetailedTreatyInfo(sender, treaty);
        return true;
    }
    
    private boolean handleList(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (playerCoalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        Collection<Treaty> treaties = plugin.getTreatyManager().getCoalitionTreaties(playerCoalition.getId());
        
        if (treaties.isEmpty()) {
            MessageUtils.sendInfo(sender, "📜 No treaties found for your coalition.");
            return true;
        }
        
        MessageUtils.sendInfo(sender, "📜 Coalition Treaties (" + treaties.size() + "):");
        
        for (Treaty treaty : treaties) {
            String statusColor = getStatusColor(treaty.getStatus());
            Coalition other = getOtherCoalition(treaty, playerCoalition.getId());
            String partnerName = other != null ? other.getName() : "Unknown";
            
            MessageUtils.sendMessage(sender, "§b• " + treaty.getType().getEmoji() + " " + treaty.getName() + 
                " §7with §f" + partnerName + " " + statusColor + "[" + treaty.getStatus().name() + "]");
        }
        
        return true;
    }
    
    private void showDetailedTreatyInfo(CommandSender sender, Treaty treaty) {
        Coalition proposer = plugin.getCoalitionManager().getCoalition(treaty.getProposerCoalitionId());
        Coalition target = plugin.getCoalitionManager().getCoalition(treaty.getTargetCoalitionId());
        
        MessageUtils.sendInfo(sender, "📜 Treaty Information:");
        MessageUtils.sendMessage(sender, "§7Name: §f" + treaty.getName());
        MessageUtils.sendMessage(sender, "§7Type: §f" + treaty.getType().getDisplayName() + " " + treaty.getType().getEmoji());
        MessageUtils.sendMessage(sender, "§7Status: " + getStatusColor(treaty.getStatus()) + treaty.getStatus().name());
        
        if (proposer != null && target != null) {
            MessageUtils.sendMessage(sender, "§7Between: §f" + proposer.getName() + " §7and §f" + target.getName());
        }
        
        MessageUtils.sendMessage(sender, "§7Proposed: §f" + treaty.getProposedDate().toLocalDate());
        
        if (treaty.getAcceptedDate() != null) {
            MessageUtils.sendMessage(sender, "§7Accepted: §f" + treaty.getAcceptedDate().toLocalDate());
        }
        
        if (treaty.getExpiryDate() != null) {
            MessageUtils.sendMessage(sender, "§7Expires: §f" + treaty.getExpiryDate().toLocalDate());
        }
        
        if (!treaty.getDescription().isEmpty()) {
            MessageUtils.sendMessage(sender, "§7Description: §f" + treaty.getDescription());
        }
        
        if (!treaty.getTerms().isEmpty()) {
            MessageUtils.sendMessage(sender, "§7Terms:");
            int termNumber = 1;
            for (String term : treaty.getTerms()) {
                MessageUtils.sendMessage(sender, "§7  " + termNumber++ + ". §f" + term);
            }
        }
    }
    
    private String getStatusColor(Treaty.TreatyStatus status) {
        return switch (status) {
            case ACTIVE -> "§a";
            case PROPOSED -> "§e";
            case DECLINED, REVOKED -> "§c";
            case EXPIRED -> "§7";
        };
    }
    
    private Coalition getOtherCoalition(Treaty treaty, String currentCoalitionId) {
        String otherId = treaty.getProposerCoalitionId().equals(currentCoalitionId) 
            ? treaty.getTargetCoalitionId() 
            : treaty.getProposerCoalitionId();
        
        return plugin.getCoalitionManager().getCoalition(otherId);
    }
    
    private Treaty findTreatyByName(String name, String coalitionId) {
        return plugin.getTreatyManager().getCoalitionTreaties(coalitionId).stream()
                .filter(t -> t.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }
    
    private void sendHelpMessage(CommandSender sender) {
        MessageUtils.sendInfo(sender, "📜 Treaty Commands:");
        MessageUtils.sendMessage(sender, "§b/treaty propose <coalition> <name> §7- Propose a treaty");
        MessageUtils.sendMessage(sender, "§b/treaty accept <name> §7- Accept a treaty proposal");
        MessageUtils.sendMessage(sender, "§b/treaty decline <name> §7- Decline a treaty proposal");
        MessageUtils.sendMessage(sender, "§b/treaty revoke <name> §7- Revoke an active treaty");
        MessageUtils.sendMessage(sender, "§b/treaty info <name> §7- View treaty details");
        MessageUtils.sendMessage(sender, "§b/treaty list §7- List your coalition's treaties");
        MessageUtils.sendMessage(sender, "§b/treaty book <name> §7- Get treaty as a book");
        MessageUtils.sendMessage(sender, "§b/treaty addterm <name> <term> §7- Add treaty term");
        MessageUtils.sendMessage(sender, "§b/treaty removeterm <name> <term> §7- Remove treaty term");
    }
    
    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, 
                                                @NotNull String alias, @NotNull String[] args) {
        
        if (args.length == 1) {
            return Arrays.asList("propose", "accept", "decline", "revoke", "info", "list", 
                "book", "addterm", "removeterm", "help")
                .stream()
                .filter(s -> s.toLowerCase().startsWith(args[0].toLowerCase()))
                .collect(Collectors.toList());
        }
        
        if (args.length == 2) {
            String subcommand = args[0].toLowerCase();
            
            if ("propose".equals(subcommand)) {
                return plugin.getCoalitionManager().getPublicCoalitions().stream()
                    .map(Coalition::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
            }
            
            if (Arrays.asList("accept", "decline", "revoke", "info", "book", "addterm", "removeterm").contains(subcommand)) {
                if (sender instanceof Player player) {
                    Coalition coalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
                    if (coalition != null) {
                        return plugin.getTreatyManager().getCoalitionTreaties(coalition.getId()).stream()
                            .map(Treaty::getName)
                            .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                            .collect(Collectors.toList());
                    }
                }
            }
        }
        
        return null;
    }
}