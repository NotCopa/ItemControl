<div align="center">

<img src="banner.png" alt="NoCoPa • ItemControl" width="100%">

<br><br>

# ⚡ ItemControl

### Remove any item or block from the **entire server** — inventories, containers, drops, frames & placed blocks.

<br>

[![Version](https://img.shields.io/badge/version-1.0.0-blue?style=for-the-badge)](https://github.com)
[![Paper](https://img.shields.io/badge/Paper-1.21%20→%2026.3-00AA00?style=for-the-badge&logo=minecraft&logoColor=white)](https://papermc.io)
[![Java](https://img.shields.io/badge/Java-21%20%7C%2025-orange?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org)
[![License](https://img.shields.io/badge/license-All%20Rights%20Reserved-red?style=for-the-badge)]()
[![Author](https://img.shields.io/badge/Author-NoCoPa-9B59B6?style=for-the-badge)](https://t.me/nocopa)

<br>

**Made with 💜 by [NoCoPa](https://t.me/nocopa)**

</div>

---

## ✨ Features

- 🖱️ **Beautiful GUI system** — Add items by simply placing them in an inventory menu
- ✅ **Confirmation menu** with countdown before mass deletion
- 🗑️ **Full server cleanup**:
  - Player inventories & ender chests
  - Loaded containers (chests, barrels, hoppers, shulkers…)
  - Dropped item entities
  - Item frames
  - Equipped armor & offhand
  - Placed blocks in loaded chunks
- 📄 **Paginated management menu** with Undo / Redo
- 📝 **Action logging** (`log.txt`)
- 🎨 **Full MiniMessage support** + legacy `&` colors + `&#RRGGBB` hex
- 🔊 Configurable sounds, titles, buttons & messages
- ⚙️ Highly configurable scan limits & performance budgets
- 🔄 Live reload with `/itemcontrol reload`

---

## 🎯 Compatibility

| Server Version       | Java | Profile        | Status          |
|----------------------|------|----------------|-----------------|
| **Paper 1.21.x**     | 21   | default        | ✅ Fully supported |
| **Paper 26.2**       | 25   | `paper-26.2`   | ✅ Fully supported |
| **Paper 26.3**       | 25   | `paper-26.3`   | ✅ Fully supported |

> **Note:** Paper 26.x requires **Java 25**.  
> Folia is **not** supported in this version (region-safe rewrite planned).

---

## 📥 Installation

1. Download the correct JAR for your server version
2. Drop `ItemControl.jar` into your `plugins/` folder
3. Start / restart the server
4. (Optional) Edit `plugins/ItemControl/config.yml`
5. Enjoy full control over banned items

---

## 🎮 Commands

| Command                    | Description                              | Permission          |
|----------------------------|------------------------------------------|---------------------|
| `/itemcontrol`             | Open the **Add Items** menu              | `itemcontrol.admin` |
| `/itemcontrol menu`        | Same as above                            | `itemcontrol.admin` |
| `/itemcontrol info`        | View currently deleted items             | `itemcontrol.admin` |
| `/itemcontrol delete`      | Manage list (Q to remove entries)        | `itemcontrol.admin` |
| `/itemcontrol reload`      | Reload config + deletion list            | `itemcontrol.admin` |
| `/itemcontrol help`        | Show help                                | `itemcontrol.admin` |

Permission defaults to **op**.

---

## 🎨 MiniMessage & Colors

ItemControl has **first-class MiniMessage support**.

You can use everything:

```yaml
gui:
  titles:
    confirm: "<gradient:#1aff00:#00d5ff>Are you sure?</gradient>"
  buttons:
    yes: "<#1aff00><bold>Confirm"
    no: "<#ff0000>Cancel"
```

Also fully supports classic formatting:

```yaml
messages:
  prefix: "&8[&bItemControl&8] &7"
  blocked: "&#ff5555This item has been deleted from the server."
```

---

## 🛠️ Building from Source

```bash
# Paper 1.21.x (Java 21)
mvn clean package

# Paper 26.2 (Java 25)
mvn -Ppaper-26.2 clean package

# Paper 26.3 (Java 25)
mvn -Ppaper-26.3 clean package
```

Output: `target/ItemControl.jar`

---

## ⚙️ Configuration Files

| File                  | Purpose                              |
|-----------------------|--------------------------------------|
| `config.yml`          | Messages, GUI, sounds, scan settings |
| `delete-blocks.yml`   | Current list of deleted materials    |
| `log.txt`             | Action history                       |

---

## ⚠️ Important Notes

- Always **backup** your world before running large deletions
- The plugin only scans **loaded** chunks (does not force-load entire worlds)
- Use scan budgets wisely on large servers
- Test on a staging server first

---

## 💜 Author

**NoCoPa**

- Telegram: [@nocopa](https://t.me/nocopa)
- Currently working on **Voltaryon**

---

<div align="center">

**ItemControl** — Because some items just shouldn't exist on your server.

Made with ❤️ by NoCoPa

</div>
