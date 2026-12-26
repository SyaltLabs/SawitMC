[![ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/P5P1DB75T)
# Description
SawitMC - Sawit (Oil Palm Tree) Plugin For Minecraft Java Server. A satirical take on oil palm plantations: plant, harvest and sell. If you have a question, please open an [issue](https://github.com/SyaltLabs/SawitMC/issues/new)

# Features
>- Custom Sawit (Oil Palm) models through a resource pack
>- 4 growth stages: Bibit (Sapling), Bayi (Baby), Remaja (Young), Dewasa (Mature)
>- Harvest TBS (Fresh Fruit Bunches) from mature trees
>- GUI Sawit Collector (Pengepul Sawit) with a price that drops as players sell more
>- Pays in emeralds, or through your economy plugin command
>- Environmental effects around mature trees (block damage is off by default)
>- Weather effects: visual floods around plantations when it rains, water dries up when it is clear
>- Forest concessions: cut or burn natural forest, with haze (off by default)
>- Ranks from total TBS sold: Petani, Juragan, Cukong, Pahlawan Devisa
>- Automatic resource pack sending with a fallback GUI
>- Configuration
>- Compatible with Paper

# Download
| Version | JAR                                                                                       | Resource Pack                                                                                          | Minecraft Support | Software Support |
|---------|-------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------|-------------------|------------------|
| 1.0.0   | [DOWNLOAD](https://github.com/SyaltLabs/SawitMC/releases/download/1.0.0/SawitMC-1.0.0.jar) | [DOWNLOAD](https://github.com/SyaltLabs/SawitMC/releases/download/1.0.0/SawitMC-resourcepack.zip) | 1.21 - 26.x       | Paper            |

# Installation
1. Download the [plugin](https://github.com/SyaltLabs/SawitMC/releases/download/1.0.0/SawitMC-1.0.0.jar)
2. Put plugin to **plugins** file
3. Restart the server
4. Set up the resource pack (see below)

# Permission
| Command                      | Description                          | Permission     | Default | Console Support | Aliases |
|------------------------------|--------------------------------------|----------------|---------|-----------------|---------|
| /sawit give [player] [amount] | Give Sawit (Oil Palm) saplings       | sawitmc.give   | OP      | YES             | NONE    |
| /sawit grow                  | Speed up nearby trees (testing)      | sawitmc.grow   | OP      | NO              | NONE    |
| /sawit reload                | Reload config                        | sawitmc.reload | OP      | YES             | NONE    |
| ---                          | Bypass owner protection              | sawitmc.bypass.protect | OP | ---      | ---     |
| /sawit jual                  | Open the Sawit Collector (sell) GUI  | NONE           | YES     | NO              | NONE    |
| /sawit pack                  | Open the resource pack GUI           | NONE           | YES     | NO              | NONE    |
| /sawit izin                  | Buy a concession permit              | NONE           | YES     | NO              | NONE    |
| /sawit top                   | Show the top Sawit sellers           | NONE           | YES     | YES             | NONE    |
| /sawit hutan                 | Show forest statistics               | NONE           | YES     | YES             | NONE    |

# How to Play
1. Right-click grass or dirt with a Bibit Sawit (Oil Palm Sapling)
2. Right-click the tree to check its progress
3. Right-click a mature tree with fruit to harvest TBS
4. Sell it with `/sawit jual`
5. Left-click a tree to cut it down

# Resource Pack
Upload the zip and set its direct link in `config.yml`. Leave `url` empty to disable automatic sending.
```yaml
resource-pack:
  enabled: true
  url: ""
  sha1: ""
  force: false
```

# Tree Model
Each tree is built from several item displays (trunk, fronds, fruit bunches), so it needs the resource pack. A mature palm is about 8 blocks tall and 10 blocks wide.
```yaml
tree-model:
  scale: 1.0       # 0.4 - 2.0
  view-range: 1.5  # lower it if a big plantation drops FPS
```

# Market
Growth times and prices are set in `config.yml`. Growth is in seconds and only runs while the chunk is loaded.
```yaml
growth:
  bibit: 60
  bayi: 120
  remaja: 180
  buah: 120

market:
  base-price: 5
  min-price: 1
  drop-every: 16
  recovery-per-minute: 8
  payout-command: ""
```
For an economy plugin, set for example `payout-command: "eco give %player% %amount%"`.

# Build
Requires Java 21. Run `mvn package`, the jar is in `target/`.
