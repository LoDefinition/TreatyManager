# Treaty Manager Plugin

A comprehensive Minecraft Spigot plugin for managing coalitions and treaties between players.

**Version:** 1.0.0  
**Author:** HiDefinition  
**Minecraft Version:** 1.21.7  

## Features

- 🏛️ **Coalition System**: Create and manage player coalitions with hierarchical permissions
- 📜 **Treaty Management**: Propose, accept, and manage various types of treaties between coalitions
- 📚 **Book Integration**: Share treaties as readable in-game books
- 🛡️ **Security**: Comprehensive input validation and rate limiting
- 🎨 **Professional UI**: Clean, formatted messages with blue, white, and aqua accents
- ⚙️ **Permissions**: Granular permission system for all features
- 🔧 **Configurable**: Extensive configuration options

## Treaty Types

- 🕊️ **Non-Aggression Pact**: Mutual peace agreements
- 💰 **Trade Agreement**: Commercial partnerships
- ⚔️ **Military Alliance**: Defensive and offensive alliances
- ☮️ **Peace Treaty**: Formal peace declarations
- 📜 **Custom Agreement**: Custom treaty types

## Commands

### Coalition Commands
- `/coalition create <name>` - Create a new coalition
- `/coalition invite <player>` - Invite a player to your coalition
- `/coalition kick <player>` - Remove a player from your coalition
- `/coalition leave` - Leave your current coalition
- `/coalition disband` - Disband your coalition (leaders only)
- `/coalition info` - View detailed coalition information
- `/coalition list` - Browse all public coalitions
- `/coalition tag <tag>` - Set coalition tag (up to 6 characters)
- `/coalition description <text>` - Set coalition description
- `/coalition promote <player>` - Promote member to moderator
- `/coalition demote <player>` - Demote moderator to member

### Treaty Commands
- `/treaty propose <coalition> <name>` - Propose a treaty to another coalition
- `/treaty accept <name>` - Accept a pending treaty proposal
- `/treaty decline <name>` - Decline a treaty proposal
- `/treaty revoke <name>` - Revoke an active treaty
- `/treaty info <name>` - View detailed treaty information
- `/treaty list` - List your coalition's treaties
- `/treaty book <name>` - Get a treaty as a readable book
- `/treaty addterm <name> <term>` - Add a term to a treaty (before acceptance)
- `/treaty removeterm <name> <term>` - Remove a term from a treaty

### General Commands
- `/treaties` - View your coalition's treaties
- `/treaties active` - View only active treaties
- `/treaties pending` - View pending proposals
- `/treaties all` - View all server treaties (admin only)
- `/treaties expired` - View expired treaties (admin only)

## Permissions

### Basic Permissions
- `treatymanager.use` - Basic plugin usage (default: true)
- `treatymanager.view` - View coalitions and treaties (default: true)

### Coalition Permissions
- `treatymanager.coalition.create` - Create coalitions (default: true)
- `treatymanager.coalition.disband` - Disband coalitions (default: true)
- `treatymanager.coalition.invite` - Invite players (default: true)
- `treatymanager.coalition.kick` - Kick players (default: true)
- `treatymanager.coalition.leave` - Leave coalitions (default: true)

### Treaty Permissions
- `treatymanager.treaty.create` - Create treaties (default: true)
- `treatymanager.treaty.propose` - Propose treaties (default: true)
- `treatymanager.treaty.accept` - Accept treaties (default: true)
- `treatymanager.treaty.decline` - Decline treaties (default: true)
- `treatymanager.treaty.revoke` - Revoke treaties (default: true)

### Administrative Permissions
- `treatymanager.admin` - Full administrative access (default: op)
- `treatymanager.*` - All permissions (default: op)

## Security Features

- **Input Validation**: All user inputs are sanitized and validated
- **Rate Limiting**: Prevents command spam and abuse
- **Profanity Filter**: Blocks inappropriate content
- **XSS Protection**: Prevents cross-site scripting attempts
- **SQL Injection Protection**: Blocks malicious database queries
- **Command Injection Protection**: Prevents system command execution
- **Daily Limits**: Limits coalition creation and treaty proposals per day

## Installation

1. Download the TreatyManager.jar file
2. Place it in your server's `plugins` folder
3. Restart your server
4. Configure the plugin in `plugins/TreatyManager/config.yml`
5. Set permissions as needed

## Configuration

The plugin includes extensive configuration options in `config.yml`:

- Coalition size limits
- Treaty expiration settings
- Security features
- Message customization
- GUI settings
- Rate limiting options

## Building from Source

```bash
mvn clean package
```

The compiled plugin will be in the `target` folder.

## Support

For support, issues, or feature requests, please contact HiDefinition.

## License

This plugin is developed by HiDefinition. All rights reserved.