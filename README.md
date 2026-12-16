# modlist

## English

English | [中文](#中文)

A client-side Fabric mod for Minecraft: Java Edition that lets you edit the mod-related communication between your client and a multiplayer server:

- Join servers whose mods do not match yours, and see in chat what differs. Joining despite mismatched Fabric Mod Protocols is off by default.
- Join servers that send blocks, items or other registry entries your client does not have, shown as placeholders you choose. This is off by default.
- Choose what the server learns about your mods: the client brand, which mods are hidden, and which mods are faked. One click mimics a vanilla client, mimics the server's mod set, or restores your real mods.
- Use different settings for each server, also reachable from the Edit Server screen with [serverlist](https://github.com/urntt/serverlist).
- Turn the mod off with one button, or manage its settings in [OneConfig](https://modrinth.com/mod/oneconfig).

## Risks

**Read this before using the mod in multiplayer.**

- **Server rules and anti-cheat.** Changing your client brand or the mods you report is a form of disguise. Servers may forbid it, and anti-cheat or mod detection systems may notice it. You may be kicked or banned. Check each server's rules.
- **Ignoring Mod Protocol mismatches.** Fabric's Mod Protocols let mods require each other on the client and the server. A mod that requires a counterpart which the other side lacks, or has in another version, may misbehave, get you disconnected later, or crash the game.
- **Ignoring unknown registry entries.** The server's content that your client lacks is replaced with placeholders. That content cannot work properly:
  - Placeholder blocks do not behave like the real blocks; walking into or through them can get your movement set back.
  - When the server sends data your client cannot decode, for example an item carrying an unknown component, you are disconnected with a network protocol error.
  - If your client also has content mods and the server's extra content is mixed in between, blocks of other mods may look wrong.
  - In the worst case the game crashes.
- **Faked mods.** The server may send data to a faked mod or wait for an answer it never gets. You may then get stuck while joining and time out, or be kicked.
- **Hidden mods.** A hidden mod cannot talk to the server, so its multiplayer features stop working. Hiding Fabric API's `fabric` namespace gets you disconnected by servers whose mods add content.
- **Mimic Vanilla** disables the multiplayer features of all your mods, and Fabric servers whose mods add required content or require a mod on the client still refuse vanilla clients. **Mimic Server** fakes every mod the server announces, with the risks of faked mods.
- **No complete disguise.** Servers can still notice mods in other ways, for example through their behavior or through resource pack checks.
- **Server list.** The server list still marks servers whose Mod Protocols do not match as incompatible, because the mod does not change server list pings.
- **Fabric API internals.** Parts of the mod rely on Fabric API's internal classes and may stop working after a Fabric API update until the mod is updated.

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api).
2. Download the jar from this repository's [Releases](https://github.com/urntt/modlist/releases) page. Each release supports a single Minecraft version, shown after the `+` in its version number. For example, `1.0.0+26.3` is for Minecraft 26.3.
3. Put the jar into your `.minecraft/mods` folder.

These mods are optional:

- [Mod Menu](https://modrinth.com/mod/modmenu) opens the mod's settings from its mod list.
- [OneConfig](https://modrinth.com/mod/oneconfig) can hold the general and default settings; see [Mode](#mode).
- [serverlist](https://github.com/urntt/serverlist) adds a **modlist Settings...** button to the Add Server and Edit Server Info screens.

## Usage

Out of the box the mod changes nothing about what your client sends. It only shows join notices and records a report about each server.

Open the settings with the **Open modlist Settings** key binding in **Options → Controls → Key Binds** (unbound by default), or from Mod Menu or OneConfig. All settings are saved to `config/modlist.json` as soon as you change them.

### Mode

The first button of the settings screen chooses where the settings come from:

| Mode | Meaning |
| --- | --- |
| Disabled | The mod changes nothing: servers see your real brand and mods, servers with content or Mod Protocols your client lacks disconnect you as usual, and there are no join notices. Your settings are kept, greyed out. |
| Custom | The settings on the mod's own screens apply. |
| OneConfig | The join notices and default settings set in OneConfig apply. The mod's screen shows them greyed out, and **Open in OneConfig...** opens them in OneConfig. Server settings still come from the mod's own screens, which OneConfig's **Server Settings** button also opens. The toggle on the mod's OneConfig card turns the mod off like Disabled. Only offered while OneConfig is installed. |

Until you choose a mode, OneConfig mode applies while OneConfig is installed, and Custom mode otherwise. If `config/modlist.json` selects OneConfig but OneConfig is not installed, the custom settings apply until it is installed again. OneConfig keeps its values in `config/modlist-oneconfig.json`.

### How servers see your mods

Fabric servers do not receive a full list of your mods. They see:

- your **client brand**, which is `fabric` on Fabric clients;
- the **channels** your mods register for networking, named like `modid:channel`, so their namespaces reveal most networking mods;
- your answer to the server's **Fabric Mod Protocols**: which of the protocols the server announced your client supports, in which versions, and which protocols your mods require on the server that it lacks. A mod that declares no protocol ID gets `mod:<mod ID>`;
- the **mod list** vanilla sends since Minecraft 26.4, which vanilla and Fabric leave empty;
- the data your mods send, and their answers to the server's login queries;
- translations: a server can put a mod's translation key or key binding name on a sign or an item and read back what your client turns it into.

Mods without channels or Mod Protocols are invisible to servers, except through translations. Hiding and faking mods applies to channels, Mod Protocols and the mod list alike: a Mod Protocol named `mod:<mod ID>` belongs to that mod ID, any other to its own namespace.

### Join notices

After you join a server, chat lists, when there are any:

- the registry entries that were ignored, grouped by namespace (hover for details);
- the Mod Protocol mismatches that were ignored, with both sides' versions (hover for details);
- the mods the server has and your client does not;
- your mods the server announced no channels for. The server only announces the channels it receives on, so this also lists mods that only receive data from the server.

These are informational; differences never block joining. Turn them off with **Join Notices** on the main settings screen, or in OneConfig in OneConfig mode.

### Settings profiles

All connection settings belong to a profile. The **Default Settings** apply to every server without its own settings. **Server Settings** lists per-server profiles: type an address and press **Add** to add one as a copy of the default settings that apply, then **Edit** it. With serverlist installed, **modlist Settings...** on the Edit Server Info screen opens the profile of that server's saved address, adding it if none matches. Each matches by the address you connect to, ignoring case. An address without a port, such as `mc.example.com`, matches the server on any port; with a port, such as `mc.example.com:25566`, only that port. The first matching profile is used, and profiles that never match because an earlier one matches first are shown in red.

The **Server Report** shows the last server's address, which settings were used, the server's brand and channels by namespace, the channels hidden and faked, the server's Mod Protocols, the Mod Protocols hidden, faked and ignored, and the registry entries ignored. **Edit Settings for This Server** opens or creates that server's profile.

Singleplayer worlds, worlds you open to LAN, and server list pings are never affected.

### Joining

| Setting | Default | Meaning |
| --- | --- | --- |
| Ignore Mod Protocol Mismatches | Off | Join servers whose Fabric Mod Protocols do not match yours instead of disconnecting: when your client lacks a mod the server requires or has another version of it, or when one of your mods requires a mod on the server that the server lacks. See [Risks](#risks). When off and you are disconnected, the disconnect message points to this setting. |
| Ignore Unknown Registry Entries | Off | Join servers that send registry entries or registries your client does not have instead of being disconnected. See [Risks](#risks). When off and a server is refused, the disconnect message points to this setting. |
| Placeholders | Air, air, marker | What the server's unknown blocks, items and entity types appear as. The marker entity is invisible. Any block, item or entity type ID works, for example `minecraft:barrier`. Unknown entries of other registries use that registry's default entry or its first entry; `placeholders` in `config/modlist.json` can set them too. |

### Reported to the server

**Reported Mods** chooses what the server sees:

| Value | Brand | Hidden mods | Faked mods |
| --- | --- | --- | --- |
| Unchanged (default) | real | none | none |
| Mimic Vanilla | `vanilla` | all, and their data and login answers are suppressed | none |
| Mimic Server | real | those the server does not announce: channels it has no channel in, Mod Protocols it did not announce | every channel and Mod Protocol the server announces |
| Custom | the settings below | the settings below | the settings below |

The custom settings are only shown when **Custom** is selected. Choosing another value keeps them for later.

| Setting | Default | Meaning |
| --- | --- | --- |
| Client brand | empty | The brand to report, for example `vanilla`. Empty keeps the real brand. |
| Hidden Mods | none | Channel namespaces whose channels, data and login answers are hidden from the server. The `minecraft` namespace cannot be hidden. |
| Fake Mods | none | Mods to claim although they are not installed. A mod ID claims every channel the server announces in that namespace and every Mod Protocol the server announces for it; a full ID such as `examplemod:handshake` claims that channel, or that Mod Protocol if the server announces it. The server only announces the channels it receives on, so a server mod that checks a different channel needs that channel's full ID. |
| Protect Hidden Mods' Translations | On | Shown unless the value is **Unchanged**. Signs you edit and anvil names keep hidden mods' translation keys and key binding names untranslated, as a client without those mods would. |

## Development

Building requires the JDK version set by `java_version` in `gradle.properties`.

Build the mod:

```bash
./gradlew build
```

The jar is written to `build/libs/`.

Run the client game tests, which start Minecraft, check the configuration and the decisions about what to report and what to ignore, and connect to a local dedicated server to check every report mode, ignored registry entries with their placeholders, and translation probing protection:

```bash
./gradlew runClientGameTest
```

The game tests need a display. On a headless Linux machine, run them under Xvfb. Xvfb offers no sRGB-capable OpenGL visuals, so install Mesa's Vulkan driver (`mesa-vulkan-drivers` on Ubuntu) for the game to fall back to. That driver, lavapipe, runs on the CPU, and the game only uses such a device when the system property `renderpearl.vulkan.allowcpudevice` is set, which `build.gradle` does for the test run only:

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

Screenshots taken by the tests are saved to `build/run/clientGameTest/screenshots/`.

The development client and the tests load serverlist. To load OneConfig as well, which offers the OneConfig mode and runs the tests that need it, add `-PoneConfigRuntime=true`:

```bash
./gradlew runClientGameTest -PoneConfigRuntime=true
```

The icon is rendered from `art/icon.svg`:

```bash
rsvg-convert -w 512 -h 512 art/icon.svg -o src/main/resources/assets/modlist/icon.png
```

The multiplayer tests start a local dedicated server in the same JVM, so the test setup in `build.gradle` accepts the [Minecraft EULA](https://aka.ms/MinecraftEULA) for that test server.

## License

[MIT](LICENSE)

## 中文

[English](#english) | 中文

一个适用于 Minecraft: Java Edition 的客户端 Fabric 模组，可以编辑你的客户端与多人游戏服务器之间与模组相关的通信：

- 加入模组与你不匹配的服务器，并在聊天栏中查看有哪些差异。Fabric 模组协议不匹配时仍然加入的功能默认关闭。
- 加入发送了你的客户端没有的方块、物品或其他注册项的服务器，这些内容会显示为你选择的占位项。此功能默认关闭。
- 选择服务器能得知你的哪些模组信息：客户端品牌、隐藏哪些模组以及伪装哪些模组。只需点击一下，就能模仿原版客户端、模仿服务器的模组组合，或者恢复你真实的模组。
- 为每个服务器使用不同的设置，安装 [serverlist](https://github.com/urntt/serverlist) 后也可以从编辑服务器界面打开这些设置。
- 用一个按钮关闭模组，或者在 [OneConfig](https://modrinth.com/mod/oneconfig) 中管理它的设置。

## 风险

**在多人游戏中使用该模组之前，请先阅读本节。**

- **服务器规则和反作弊**：更改客户端品牌或上报的模组是一种伪装。服务器可能禁止这种行为，反作弊或模组检测系统也可能发现它。你可能会被踢出或封禁。请查看各服务器的规则。
- **忽略模组协议不匹配**：Fabric 的模组协议让模组可以要求客户端和服务器上都有对应的模组。如果一个模组要求的对应模组在另一端缺失或版本不同，它可能会出现异常、之后导致你断开连接，或者让游戏崩溃。
- **忽略未知注册项**：服务器上有而你的客户端没有的内容会被替换为占位项。这些内容无法正常工作：
  - 占位方块的行为与真实的方块不同；走进或穿过它们可能导致你的移动被拉回。
  - 当服务器发送了你的客户端无法解码的数据时，例如带有未知组件的物品，你会因网络协议错误而断开连接。
  - 如果你的客户端也装了内容模组，而服务器的额外内容夹在其中，其他模组的方块可能会显示错误。
  - 最坏的情况下，游戏会崩溃。
- **伪装的模组**：服务器可能会向伪装的模组发送数据，或者等待一个永远不会收到的回应。这时你可能会在加入时卡住并超时，或者被踢出。
- **隐藏的模组**：被隐藏的模组无法与服务器通信，因此它的多人游戏功能会失效。隐藏 Fabric API 的 `fabric` 命名空间会导致你被那些模组添加了内容的服务器断开连接。
- **模仿原版**会禁用你所有模组的多人游戏功能，而如果 Fabric 服务器的模组添加了必需的内容或要求客户端安装某个模组，这些服务器仍会拒绝原版客户端。**模仿服务端**会伪装服务器宣告的每个模组，因此也有伪装模组的风险。
- **无法完全伪装**：服务器仍然可以通过其他方式发现模组，例如通过模组的行为或资源包检查。
- **服务器列表**：服务器列表仍会把模组协议不匹配的服务器标记为不兼容，因为该模组不会改变服务器列表的 Ping。
- **Fabric API 内部实现**：该模组的部分功能依赖于 Fabric API 的内部类，在 Fabric API 更新后可能会失效，直到该模组更新为止。

## 安装

1. 安装 [Fabric Loader](https://fabricmc.net/use/) 和 [Fabric API](https://modrinth.com/mod/fabric-api)。
2. 从仓库的[发布页](https://github.com/urntt/modlist/releases)下载模组。每个模组版本都支持一个特定的 Minecraft 版本（模组版本号中加号后面那部分就对应这个版本的模组支持的 Minecraft 版本，比如模组版本 `1.0.0+26.3` 对应 Minecraft 26.3）。
3. 将下载的模组 jar 放进 `.minecraft/mods` 文件夹。

以下模组为可选安装：

- [Mod Menu](https://modrinth.com/mod/modmenu)：可以从它的模组列表中打开该模组的设置。
- [OneConfig](https://modrinth.com/mod/oneconfig)：可以保存通用设置和默认设置，详见[模式](#模式)。
- [serverlist](https://github.com/urntt/serverlist)：会在“添加服务器”和“编辑服务器信息”界面上添加 **modlist 设置...** 按钮。

## 使用

在默认情况下，该模组不会改变你的客户端发送的任何内容。它只会显示进服提示，并为每个服务器记录一份报告。

可以通过**选项 → 按键控制 → 按键绑定**中的**打开 modlist 设置**按键绑定（默认未绑定）打开设置，也可以从 Mod Menu 或 OneConfig 打开。所有设置在修改后都会立即保存到 `config/modlist.json`。

### 模式

设置界面的第一个按钮用于选择设置的来源：

| 模式 | 说明 |
| --- | --- |
| 禁用 | 模组不做任何改动：服务器会看到你真实的客户端品牌和模组，含有你的客户端缺少的内容或模组协议的服务器会照常断开你的连接，也不会显示进服提示。你的设置会被保留，并以灰色显示。 |
| 自定义 | 使用模组自身界面中的设置。 |
| OneConfig | 使用在 OneConfig 中设置的进服提示和默认设置。模组的界面会以灰色显示这些设置，**在 OneConfig 中打开...** 会在 OneConfig 中打开它们。各服务器设置仍来自模组自身的界面，OneConfig 中的**各服务器设置**按钮也会打开这些界面。模组 OneConfig 卡片上的开关会像禁用模式一样关闭模组。只有安装了 OneConfig 时才能选择此模式。 |

在手动选择模式之前，如果安装了 OneConfig，则使用 OneConfig 模式，否则使用自定义模式。如果 `config/modlist.json` 中选择了 OneConfig，但没有安装 OneConfig，那么在重新安装 OneConfig 之前会使用自定义设置。OneConfig 会把它的值保存在 `config/modlist-oneconfig.json` 中。

### 服务器如何看到你的模组

Fabric 服务器不会收到你的完整模组列表。它们能看到的是：

- 你的**客户端品牌**，在 Fabric 客户端上为 `fabric`；
- 你的模组为联网注册的**频道**，名称形如 `modid:channel`，因此它们的命名空间会暴露大多数联网模组；
- 你对服务器的 **Fabric 模组协议**的应答：你的客户端支持服务器宣告的哪些协议、支持哪些版本，以及你的模组要求服务器具备而服务器缺少哪些协议。没有声明协议 ID 的模组会使用 `mod:<mod ID>`；
- 原版自 Minecraft 26.4 起发送的**模组列表**，原版和 Fabric 都会将它留空；
- 你的模组发送的数据，以及它们对服务器登录查询的应答；
- 翻译：服务器可以把某个模组的翻译键或按键名放在告示牌或物品上，然后读取你的客户端把它翻译成了什么。

没有频道和模组协议的模组对服务器是不可见的，除非通过翻译来探测。隐藏和伪装模组同样适用于频道、模组协议和模组列表：名为 `mod:<mod ID>` 的模组协议属于该模组 ID，其他模组协议则属于它自己的命名空间。

### 进服提示

加入服务器后，如果有以下内容，聊天栏会将它们列出：

- 被忽略的注册项，按命名空间分组（悬停可查看详情）；
- 被忽略的模组协议不匹配，包括双方的版本（悬停可查看详情）；
- 服务器有而你的客户端没有的模组；
- 服务器没有为其宣告频道的你的模组。服务器只会宣告它接收数据的频道，因此这里也会列出只从服务器接收数据的模组。

这些提示仅供参考；这些差异永远不会阻止你进服。可以在主设置界面上关闭**进服提示**，在 OneConfig 模式下则在 OneConfig 中关闭。

### 配置档

所有连接设置都属于某个配置档。**默认设置**适用于所有没有单独设置的服务器。**各服务器设置**列出了各个服务器的配置档：输入地址并按**添加**，即可添加一个以当前生效的默认设置为副本的配置档，然后**编辑**它。安装了 serverlist 后，“编辑服务器信息”界面上的 **modlist 设置...** 会打开该服务器已保存地址对应的配置档，如果没有匹配的配置档则会添加一个。每个配置档都按你连接时使用的地址匹配，不区分大小写。不带端口的地址（例如 `mc.example.com`）会匹配该服务器的所有端口；带端口的地址（例如 `mc.example.com:25566`）只会匹配指定端口。模组会使用第一个匹配的配置档；由于前面的配置档会先匹配而永远不会被匹配到的配置档会显示为红色。

**服务器报告**会显示上一个服务器的地址、使用了哪些设置、服务器的品牌和按命名空间分组的频道、被隐藏和伪装的频道、服务器的模组协议、被隐藏、伪装和忽略的模组协议，以及被忽略的注册项。**编辑此服务器的设置**会打开或创建该服务器的配置档。

单人世界、开放至局域网的世界以及服务器列表的 Ping 永远不受影响。

### 进服

| 设置 | 默认值 | 说明 |
| --- | --- | --- |
| 忽略模组协议不匹配 | 关闭 | 加入 Fabric 模组协议与你不匹配的服务器，而不是断开连接：包括你的客户端缺少服务器要求的模组或该模组的版本不同，以及你的某个模组要求服务器具备而服务器缺少的模组。详见[风险](#风险)。关闭时如果你被断开连接，断开连接消息会提示此设置。 |
| 忽略未知注册项 | 关闭 | 加入发送了你的客户端没有的注册项或注册表的服务器，而不是被断开连接。详见[风险](#风险)。关闭时如果服务器被拒绝，断开连接消息会提示此设置。 |
| 占位项 | 空气、空气、marker | 服务器的未知方块、物品和实体类型显示成什么。marker 实体不可见。可以使用任意方块、物品或实体类型 ID，例如 `minecraft:barrier`。其他注册表的未知条目会使用该注册表的默认条目或第一个条目；也可以通过 `config/modlist.json` 中的 `placeholders` 设置它们。 |

### 上报给服务器

**上报的模组**决定服务器能看到什么：

| 值 | 品牌 | 隐藏的模组 | 伪装的模组 |
| --- | --- | --- | --- |
| 不修改（默认） | 真实品牌 | 无 | 无 |
| 模仿原版 | `vanilla` | 全部，并且屏蔽它们的数据和登录应答 | 无 |
| 模仿服务端 | 真实品牌 | 服务器没有宣告的模组：服务器在其命名空间中没有任何频道的频道，以及服务器没有宣告的模组协议 | 服务器宣告的每个频道和模组协议 |
| 自定义 | 下方的设置 | 下方的设置 | 下方的设置 |

只有选择了**自定义**时才会显示自定义设置。选择其他值时，这些设置会被保留，供以后使用。

| 设置 | 默认值 | 说明 |
| --- | --- | --- |
| 客户端品牌 | 空 | 要上报的品牌，例如 `vanilla`。留空则保持真实品牌。 |
| 隐藏模组 | 无 | 对服务器隐藏其频道、数据和登录应答的频道命名空间。`minecraft` 命名空间不能被隐藏。 |
| 伪装模组 | 无 | 声称安装了但实际没有安装的模组。填写模组 ID 时，会声称拥有服务器在该命名空间中宣告的所有频道，以及服务器为它宣告的所有模组协议；填写完整 ID（例如 `examplemod:handshake`）时，会声称拥有该频道，或者在服务器宣告了该模组协议时声称拥有该模组协议。服务器只会宣告它接收数据的频道，因此如果服务器模组检查的是其他频道，就需要填写那个频道的完整 ID。 |
| 保护隐藏模组的翻译 | 开启 | 除非值为**不修改**，否则会显示此设置。你编辑的告示牌和铁砧中的名称会保留隐藏模组的翻译键和按键名，不进行翻译，就像没有安装这些模组的客户端一样。 |

## 开发

构建模组需要使用 `gradle.properties` 中 `java_version` 指定的 JDK 版本。

构建模组：

```bash
./gradlew build
```

生成的 jar 文件位于 `build/libs/`。

运行客户端游戏测试。测试会启动 Minecraft，检查配置以及上报什么、忽略什么的判断，并连接到本地专用服务器，检查每种上报模式、被忽略的注册项及其占位项，以及翻译探测防护：

```bash
./gradlew runClientGameTest
```

游戏测试需要图形显示环境。在无图形界面的 Linux 机器上，需要通过 Xvfb 运行测试。由于 Xvfb 不提供支持 sRGB 的 OpenGL 图形配置，因此需要安装 Mesa 的 Vulkan 驱动（Ubuntu 上的软件包为 `mesa-vulkan-drivers`），供游戏回退使用。该驱动（lavapipe）使用 CPU 运行，而只有设置了系统属性 `renderpearl.vulkan.allowcpudevice` 时，游戏才会使用这类设备，`build.gradle` 只在运行测试时设置该属性：

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

测试生成的截图保存在 `build/run/clientGameTest/screenshots/`。

开发客户端和测试会加载 serverlist。如需同时加载 OneConfig（这样可以选择 OneConfig 模式，并运行需要 OneConfig 的测试），请添加 `-PoneConfigRuntime=true`：

```bash
./gradlew runClientGameTest -PoneConfigRuntime=true
```

图标由 `art/icon.svg` 渲染生成：

```bash
rsvg-convert -w 512 -h 512 art/icon.svg -o src/main/resources/assets/modlist/icon.png
```

多人游戏测试会在同一个 JVM 中启动本地专用服务器，因此 `build.gradle` 中的测试配置会为该测试服务器接受 [Minecraft EULA](https://aka.ms/MinecraftEULA)。

## 许可证

[MIT](LICENSE)
