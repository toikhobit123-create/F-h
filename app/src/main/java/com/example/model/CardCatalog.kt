package com.example.model

import com.example.util.AppLogger

object CardCatalog {

    private const val TAG = "CardCatalog"

    internal var missingIdObserver: ((kind: String, id: String) -> Unit)? = null

    private fun logMissingId(kind: String, id: String) {
        missingIdObserver?.invoke(kind, id)
        AppLogger.e(TAG, "Invalid or missing $kind ID requested: '$id'")
    }

    val commonMapItems: List<ItemTemplate> = listOf(
        ItemTemplate(
            id = "item_common_resplendent_plate_armor",
            name = "Resplendent Plate Armor",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "Nhận +1|+2.",
            bonusPower = 1,
            bonusHealth = 2
        ),
        ItemTemplate(
            id = "item_common_chain_vest",
            name = "Chain Vest",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "Nhận Kiên Cường (Tough).",
            grantedKeyword = Keyword.TOUGH
        ),
        ItemTemplate(
            id = "item_common_consuming_wrath",
            name = "Consuming Wrath",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "Nhận +3|+0, nhưng nhận Cảm Tử (Ephemeral).",
            bonusPower = 3,
            grantedKeyword = Keyword.EPHEMERAL
        ),
        ItemTemplate(
            id = "item_common_miraculous_melody",
            name = "Miraculous Melody",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "Hòa Hợp (Attune) (Khi triệu hồi, hồi 1 mana phép).",
            grantedKeyword = Keyword.ATTUNE
        ),
        ItemTemplate(
            id = "item_common_coralcrush_gauntlets",
            name = "Coralcrush Gauntlets",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "Nhận Áp Đảo (Overwhelm).",
            grantedKeyword = Keyword.OVERWHELM
        ),
        ItemTemplate(
            id = "item_common_frost_spikes",
            name = "Frost Spikes",
            rarity = Rarity.COMMON,
            category = ItemCategory.TRIGGER,
            description = "Khi triệu hồi: Gây Đóng Băng (Frostbite) lên kẻ địch mạnh nhất.",
            onSummonFrostbiteStrongest = true
        ),
        ItemTemplate(
            id = "item_common_ancient_coin",
            name = "Ancient Coin",
            rarity = Rarity.COMMON,
            category = ItemCategory.ECONOMY,
            description = "Giảm 1 mana tiêu hao.",
            costReduction = 1
        ),
        ItemTemplate(
            id = "item_common_locket_iron_solari",
            name = "Locket of the Iron Solari",
            rarity = Rarity.COMMON,
            category = ItemCategory.TRIGGER,
            description = "Khi triệu hồi: Ban cho tôi Lá Chắn (Barrier) trong vòng này.",
            onSummonBarrier = true
        ),
        ItemTemplate(
            id = "item_common_serrated_dirk",
            name = "Serrated Dirk",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "Nhận Thách Đấu (Challenger).",
            grantedKeyword = Keyword.CHALLENGER
        ),
        ItemTemplate(
            id = "item_common_skirmishers_sabre",
            name = "Skirmisher's Sabre",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "Nhận Tấn Công Nhanh (Quick Attack).",
            grantedKeyword = Keyword.QUICK_ATTACK
        ),
        ItemTemplate(
            id = "item_common_greatclub",
            name = "Greatclub",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "Nhận +2|+0.",
            bonusPower = 2
        ),
        ItemTemplate(
            id = "item_common_giants_belt",
            name = "Giant's Belt",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "Nhận +0|+2.",
            bonusHealth = 2
        ),
        ItemTemplate(
            id = "item_common_faes_favor",
            name = "Fae's Favor",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "Nhận Tiên Linh (Fae) và Định Mệnh (Fated).",
            grantedKeyword = Keyword.FATED,
            grantedSubtype = "FAE"
        ),
        ItemTemplate(
            id = "item_common_dragon_leather",
            name = "Dragon Leather",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "Nhận +1|+1 và Cuồng Nộ (Fury).",
            bonusPower = 1,
            bonusHealth = 1,
            grantedKeyword = Keyword.FURY
        ),
        ItemTemplate(
            id = "item_common_philosophers_stone",
            name = "Philosopher's Stone",
            rarity = Rarity.COMMON,
            category = ItemCategory.TRIGGER,
            description = "Khi triệu hồi: Rút 1 lá bài.",
            onSummonDrawOne = true
        ),
        ItemTemplate(
            id = "item_common_pickaxe",
            name = "Pickaxe",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "Nhận +2|+0.",
            bonusPower = 2
        ),
        ItemTemplate(
            id = "item_common_golden_pan",
            name = "Golden Pan",
            rarity = Rarity.COMMON,
            category = ItemCategory.TRIGGER,
            description = "Khi triệu hồi: Triệu hồi 1 Poro (1 tiêu hao) ngẫu nhiên ở sân.",
            onSummonRandomOneCostPoro = true
        ),
        ItemTemplate(
            id = "item_common_speed_wraps",
            name = "Speed Wraps",
            rarity = Rarity.COMMON,
            category = ItemCategory.TRIGGER,
            description = "Đánh ra ở tốc độ Siêu Tốc (cho phép tấn công ngay khi được triệu hồi).",
            playAtBurstSpeed = true
        ),
        ItemTemplate(
            id = "item_common_studded_leather",
            name = "Studded Leather",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "Nhận +1|+1.",
            bonusPower = 1,
            bonusHealth = 1
        )
    )

    val epicMapItems: List<ItemTemplate> = listOf(
        ItemTemplate(
            id = "item_epic_focusing_crystal",
            name = "Pha Lê Tụ Điểm",
            rarity = Rarity.EPIC,
            category = ItemCategory.TRIGGER,
            description = "Mỗi khi bạn sử dụng một bài phép, tôi nhận +1|+1.",
            onSpellPlayedSelfBuff = 1
        ),
        ItemTemplate(
            id = "item_epic_trinity_force",
            name = "Tam Luyện Kiếm",
            rarity = Rarity.EPIC,
            category = ItemCategory.STAT_KEYWORD,
            description = "+3|+3, Áp Đảo, Tấn Công Nhanh (Đột Kích), Thách Đấu.",
            bonusPower = 3,
            bonusHealth = 3,
            grantedKeywords = setOf(Keyword.OVERWHELM, Keyword.QUICK_ATTACK, Keyword.CHALLENGER)
        ),
        ItemTemplate(
            id = "item_epic_hunters_machete",
            name = "Hunter's Machete",
            rarity = Rarity.EPIC,
            category = ItemCategory.STAT_KEYWORD,
            description = "Trinh Sát (Khi chỉ có các đơn vị Trinh Sát tấn công lần đầu mỗi vòng, không mất Lượt Tấn Công; phòng thủ không kích hoạt).",
            grantedKeyword = Keyword.SCOUT
        ),
        ItemTemplate(
            id = "item_epic_titans_axe",
            name = "Rìu Titan",
            rarity = Rarity.EPIC,
            category = ItemCategory.STAT_KEYWORD,
            description = "Nhận +3|+3.",
            bonusPower = 3,
            bonusHealth = 3
        ),
        ItemTemplate(
            id = "item_epic_black_cleaver",
            name = "Black Cleaver",
            rarity = Rarity.EPIC,
            category = ItemCategory.TRIGGER,
            description = "Khi triệu hồi: Nhân đôi Sức Mạnh và Máu của tôi.",
            doubleStatsOnSummon = true
        ),
        ItemTemplate(
            id = "item_epic_poro_fluft",
            name = "Bầy Poro",
            rarity = Rarity.EPIC,
            category = ItemCategory.STAT_KEYWORD,
            description = "Chi phí thành 1, chỉ số cơ bản biến thành 1|1 và thuộc nhóm Poro.",
            overrideCostToOne = true,
            setStatsToOneOne = true,
            grantedSubtype = "PORO"
        ),
        ItemTemplate(
            id = "item_epic_zhonyas_blessing",
            name = "Zhonya's Blessing",
            rarity = Rarity.EPIC,
            category = ItemCategory.TRIGGER,
            description = "Tôi không thể nhận sát thương hoặc bị tiêu diệt (yêu cầu quân cờ có chi phí gốc từ 8 trở lên).",
            cannotTakeDamageOrDie = true,
            minBaseCost = 8
        ),
        ItemTemplate(
            id = "item_epic_true_reflection",
            name = "True Reflection",
            rarity = Rarity.EPIC,
            category = ItemCategory.TRIGGER,
            description = "Xuất Trận: Triệu hồi 1 bản sao hoàn chỉnh của tôi.",
            onPlayExactCopy = true
        ),
        ItemTemplate(
            id = "item_epic_heavy_hands",
            name = "Trọng Quyền",
            rarity = Rarity.EPIC,
            category = ItemCategory.STAT_KEYWORD,
            description = "Nhận Song Kích (Tấn Công Kép).",
            grantedKeyword = Keyword.DOUBLE_ATTACK
        ),
        ItemTemplate(
            id = "item_epic_mana_deposit",
            name = "Mana Deposit",
            rarity = Rarity.EPIC,
            category = ItemCategory.ECONOMY,
            description = "Khi triệu hồi: Hồi lại số Năng Lượng bằng với chi phí của tôi.",
            refillCostManaOnSummon = true
        ),
        ItemTemplate(
            id = "item_epic_ninja_tabi",
            name = "Giày Ninja",
            rarity = Rarity.EPIC,
            category = ItemCategory.STAT_KEYWORD,
            description = "Nhận Huyền Ảo (Elusive).",
            grantedKeyword = Keyword.ELUSIVE
        ),
        ItemTemplate(
            id = "item_epic_iceborn_gauntlet",
            name = "Găng Tay Băng Giá",
            rarity = Rarity.EPIC,
            category = ItemCategory.TRIGGER,
            description = "Khi triệu hồi: Bắt giữ kẻ địch mạnh nhất.",
            onSummonCaptureStrongest = true
        ),
        ItemTemplate(
            id = "item_epic_reckoners_mark",
            name = "Dấu Ấn Kẻ Trừng Phạt",
            rarity = Rarity.EPIC,
            category = ItemCategory.TRIGGER,
            description = "+2|+2. Xuất Trận: Tôi và kẻ địch mạnh nhất tấn công lẫn nhau.",
            bonusPower = 2,
            bonusHealth = 2,
            onPlayStrikeStrongestEnemyMutual = true
        ),
        ItemTemplate(
            id = "item_epic_rally_banner",
            name = "Rally Banner",
            rarity = Rarity.EPIC,
            category = ItemCategory.TRIGGER,
            description = "Trăn Trối: Khi tôi chết, cấp thêm 1 Lượt Tấn Công cho bạn.",
            onLastBreathRally = true
        )
    )

    val rareMapItems: List<ItemTemplate> = listOf(
        ItemTemplate(
            id = "item_golden_spatula",
            name = "Xẻng Vàng",
            rarity = Rarity.RARE,
            category = ItemCategory.TRIGGER,
            description = "Khi triệu hồi: Ban cho các đồng minh khác có cùng nhóm bài phụ (tộc/hệ) với tôi +2|+2.",
            goldenSpatulaTribeBuff = true
        ),
        ItemTemplate(
            id = "item_infinity_edge",
            name = "Vô Cực Kiếm",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "+2|+0, Áp Đảo. Khi triệu hồi, có 50% tỉ lệ nhân đôi bùa lợi này (thành +4|+0).",
            bonusPower = 2,
            grantedKeyword = Keyword.OVERWHELM,
            doubleBuffChanceOnSummon = true
        ),
        ItemTemplate(
            id = "item_crystal_carrier",
            name = "Người Mang Pha Lê",
            rarity = Rarity.RARE,
            category = ItemCategory.ECONOMY,
            description = "Đầu Vòng: Nhận thêm 1 viên năng lượng trong vòng này (khi đang có mặt trên sân).",
            roundStartManaOnBoard = 1
        ),
        ItemTemplate(
            id = "item_mariners_ruse",
            name = "Mưu Kế Thủy Thủ",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "+1|+1, Rình Rập, và tôi thuộc tộc Kẻ Rình Rập.",
            bonusPower = 1,
            bonusHealth = 1,
            grantedKeyword = Keyword.LURK,
            grantedSubtype = "LURKER"
        ),
        ItemTemplate(
            id = "item_spider_fang",
            name = "Nanh Nhện",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "+1|+1, Khiếp Sợ, và tôi thuộc nhóm Nhện.",
            bonusPower = 1,
            bonusHealth = 1,
            grantedKeyword = Keyword.FEARSOME,
            grantedSubtype = "SPIDER"
        ),
        ItemTemplate(
            id = "item_diving_helmet",
            name = "Mũ Lặn",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "Biển Sâu, và tôi thuộc nhóm Quái Vật Biển.",
            grantedKeyword = Keyword.DEEP,
            grantedSubtype = "SEA_MONSTER"
        ),
        ItemTemplate(
            id = "item_nomads_medallion_rare",
            name = "Huy Chương Du Mục",
            rarity = Rarity.RARE,
            category = ItemCategory.ECONOMY,
            description = "Giảm 2 tiêu hao.",
            costReduction = 2
        ),
        ItemTemplate(
            id = "item_dragon_tooth",
            name = "Nanh Rồng",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "+1|+1, Cuồng Nộ, và tôi thuộc nhóm Rồng.",
            bonusPower = 1,
            bonusHealth = 1,
            grantedKeyword = Keyword.FURY,
            grantedSubtype = "DRAGON"
        ),
        ItemTemplate(
            id = "item_colossal_phage",
            name = "Đại Thực Bào",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "+3|+3.",
            bonusPower = 3,
            bonusHealth = 3
        ),
        ItemTemplate(
            id = "item_hearty_rations",
            name = "Khẩu Phần Thịnh Soạn",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "Hồi Phục.",
            grantedKeyword = Keyword.REGENERATION
        ),
        ItemTemplate(
            id = "item_elite_crest",
            name = "Huy Hiệu Tinh Nhuệ",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "+1|+1, Kiên Cường, và tôi thuộc nhóm Tinh Nhuệ.",
            bonusPower = 1,
            bonusHealth = 1,
            grantedKeyword = Keyword.TOUGH,
            grantedSubtype = "ELITE"
        ),
        ItemTemplate(
            id = "item_flashbomb_satchel",
            name = "Túi Bom Mù",
            rarity = Rarity.RARE,
            category = ItemCategory.TRIGGER,
            description = "Khi triệu hồi: Gài 4 Bẫy Bom Mù vào 8 lá trên cùng của bộ bài đối thủ.",
            plantFlashbombsTop8OnSummon = 4
        ),
        ItemTemplate(
            id = "item_dragons_claws",
            name = "Vuốt Rồng",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "Khiên Phép, Hồi Phục.",
            grantedKeywords = setOf(Keyword.SPELLSHIELD, Keyword.REGENERATION)
        ),
        ItemTemplate(
            id = "item_shadow_totem_rare",
            name = "Vật Tổ Bóng Đêm",
            rarity = Rarity.RARE,
            category = ItemCategory.TRIGGER,
            description = "Xuất Trận: Triệu hồi 1 bản sao Tạm Bợ của tôi.",
            onPlayEphemeralCopy = true
        ),
        ItemTemplate(
            id = "item_dragon_egg",
            name = "Trứng Rồng",
            rarity = Rarity.RARE,
            category = ItemCategory.TRIGGER,
            description = "Xuất Trận: Triệu hồi ngẫu nhiên 1 bài quân Rồng có tiêu hao cơ bản bằng hoặc thấp hơn tiêu hao cơ bản của tôi.",
            onPlaySummonRandomDragon = true
        ),
        ItemTemplate(
            id = "item_special_delivery",
            name = "Chuyển Phát Đặc Biệt",
            rarity = Rarity.RARE,
            category = ItemCategory.TRIGGER,
            description = "Tấn Công: Gài 5 Nấm Độc ngẫu nhiên vào bộ bài đối thủ.",
            onAttackPlantPuffcaps = 5
        ),
        ItemTemplate(
            id = "item_excavated_explosives",
            name = "Thuốc Nổ Khai Quật",
            rarity = Rarity.RARE,
            category = ItemCategory.TRIGGER,
            description = "Khi bạn đánh ra 1 lá bài, cho tôi +1|+1 trong vòng này.",
            onCardPlayedTempBuff = true
        ),
        ItemTemplate(
            id = "item_sea_command",
            name = "Mệnh Lệnh Biển Cả",
            rarity = Rarity.RARE,
            category = ItemCategory.TRIGGER,
            description = "Hòa Hợp. Khi triệu hồi: Sinh Sản một lượng bằng tiêu hao của tôi.",
            grantedKeyword = Keyword.ATTUNE,
            spawnCostOnSummon = true
        ),
        ItemTemplate(
            id = "item_quickstrike_blade",
            name = "Lưỡi Kiếm Tốc Chiến",
            rarity = Rarity.RARE,
            category = ItemCategory.TRIGGER,
            description = "Xuất Trận: Tôi lập tức phát động 1 đòn tấn công miễn phí.",
            onPlayFreeAttack = true
        ),
        ItemTemplate(
            id = "item_fiery_spirit",
            name = "Linh Hồn Rực Lửa",
            rarity = Rarity.RARE,
            category = ItemCategory.TRIGGER,
            description = "Xuất Trận: Kích hoạt ngẫu nhiên 2 Phúc Lành Rồng lên bản thân tôi.",
            onPlayDragonBoons = 2
        ),
        ItemTemplate(
            id = "item_savage_shield",
            name = "Khiên Hoang Dã",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "+1|+3.",
            bonusPower = 1,
            bonusHealth = 3
        ),
        ItemTemplate(
            id = "item_vampiric_scepter_rare",
            name = "Quyền Trượng Hút Huyết",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "Hút Máu.",
            grantedKeyword = Keyword.LIFESTEAL
        ),
        ItemTemplate(
            id = "item_titanic_growth",
            name = "Khổng Lồ Hóa",
            rarity = Rarity.RARE,
            category = ItemCategory.TRIGGER,
            description = "Khi triệu hồi: Nâng chỉ số cơ bản của tôi lên 8|8.",
            setBaseStatsToEightOnSummon = true
        ),
        ItemTemplate(
            id = "item_radiant_plate_armor",
            name = "Giáp Thép Rực Rỡ",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "+3|+3, nhưng tăng 1 tiêu hao.",
            bonusPower = 3,
            bonusHealth = 3,
            costReduction = -1
        )
    )

    private val legacyItems: List<ItemTemplate> = listOf(
        ItemTemplate(
            id = "item_studded_leather",
            name = "Giáp Da Nạm Đinh",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "+1|+1",
            bonusPower = 1,
            bonusHealth = 1
        ),
        ItemTemplate(
            id = "item_phage",
            name = "Búa Gỗ",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "+2|+2",
            bonusPower = 2,
            bonusHealth = 2
        ),
        ItemTemplate(
            id = "item_pickaxe",
            name = "Cuốc Chim",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "+2|+0",
            bonusPower = 2
        ),
        ItemTemplate(
            id = "item_giants_belt",
            name = "Đai Khổng Lồ",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "+0|+2",
            bonusHealth = 2
        ),
        ItemTemplate(
            id = "item_quickstrike",
            name = "Kiếm Xung Kích",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "Tấn Công Nhanh",
            grantedKeyword = Keyword.QUICK_ATTACK
        ),
        ItemTemplate(
            id = "item_double_strike",
            name = "Cổ Ngữ Liên Kích",
            rarity = Rarity.EPIC,
            category = ItemCategory.STAT_KEYWORD,
            description = "Tấn Công Kép",
            grantedKeyword = Keyword.DOUBLE_ATTACK
        ),
        ItemTemplate(
            id = "item_colossus",
            name = "Búa Khổng Lồ",
            rarity = Rarity.EPIC,
            category = ItemCategory.STAT_KEYWORD,
            description = "+3|+3 và Áp Đảo",
            bonusPower = 3,
            bonusHealth = 3,
            grantedKeyword = Keyword.OVERWHELM
        ),
        ItemTemplate(
            id = "item_elusive_cloak",
            name = "Áo Choàng Bóng Tối",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "Huyền Ảo",
            grantedKeyword = Keyword.ELUSIVE
        ),
        ItemTemplate(
            id = "item_lifesteal_orb",
            name = "Quyền Trượng Hút Máu",
            rarity = Rarity.EPIC,
            category = ItemCategory.STAT_KEYWORD,
            description = "Hút Máu",
            grantedKeyword = Keyword.LIFESTEAL
        ),
        ItemTemplate(
            id = "item_deathless_aegis",
            name = "Khiên Bất Diệt",
            rarity = Rarity.EPIC,
            category = ItemCategory.STAT_KEYWORD,
            description = "Bất Tử",
            grantedKeyword = Keyword.DEATHLESS
        ),
        ItemTemplate(
            id = "item_charging_sigil",
            name = "Ấn Ký Tích Tụ I",
            rarity = Rarity.COMMON,
            category = ItemCategory.ECONOMY,
            description = "-1 Tiêu Hao",
            costReduction = 1
        ),
        ItemTemplate(
            id = "item_nomads_medallion",
            name = "Mề Đay Du Mục",
            rarity = Rarity.EPIC,
            category = ItemCategory.ECONOMY,
            description = "-2 Tiêu Hao",
            costReduction = 2
        ),
        ItemTemplate(
            id = "item_farsight",
            name = "Thấu Thị Biến Đổi",
            rarity = Rarity.RARE,
            category = ItemCategory.TRIGGER,
            description = "Bắt Đầu Trận Đấu: Rút ta nếu chưa có trên tay.",
            farsightGameStartDraw = true
        ),
        ItemTemplate(
            id = "item_shadow_totem",
            name = "Vật Tổ Bóng Tối",
            rarity = Rarity.EPIC,
            category = ItemCategory.TRIGGER,
            description = "Triệu Hồi: Triệu hồi 1 bản sao Bóng Ma của ta.",
            onSummonEphemeralCopy = true
        ),
        ItemTemplate(
            id = "item_hextech_fabricator",
            name = "Máy Chế Tạo Hextech",
            rarity = Rarity.RARE,
            category = ItemCategory.TRIGGER,
            description = "Triệu Hồi: Ban cho ta 1 từ khóa có lợi ngẫu nhiên và Tinh Linh.",
            spiritStacks = 1,
            grantRandomKeywordOnSummon = true
        ),
        ItemTemplate(
            id = "item_mana_gem",
            name = "Nước Mắt Nữ Thần",
            rarity = Rarity.RARE,
            category = ItemCategory.ECONOMY,
            description = "-1 Tiêu Hao và Xuất Trận: Rút 1 lá.",
            costReduction = 1,
            onPlayDrawOne = true
        ),
        ItemTemplate(
            id = "item_elixir_of_skill",
            name = "Thuốc Tinh Thông",
            rarity = Rarity.COMMON,
            category = ItemCategory.TRIGGER,
            description = "Xuất Trận: Rút 1 lá.",
            onPlayDrawOne = true,
            forSpellsOnly = true
        ),
        ItemTemplate(
            id = "item_poro_attune",
            name = "Bùa Hòa Hợp",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "Hòa Hợp",
            grantedKeyword = Keyword.ATTUNE
        ),
        ItemTemplate(
            id = "item_mana_potion",
            name = "Bình Năng Lượng",
            rarity = Rarity.COMMON,
            category = ItemCategory.ECONOMY,
            description = "Xuất Trận: Hồi 1 Năng Lượng.",
            refillManaOnPlay = 1,
            forSpellsOnly = true
        ),
        ItemTemplate(
            id = "item_radiant_crest",
            name = "Ấn Ký Rực Rỡ",
            rarity = Rarity.RARE,
            category = ItemCategory.TRIGGER,
            description = "Triệu Hồi: Ban 1 từ khóa có lợi ngẫu nhiên.",
            grantRandomKeywordOnSummon = true
        ),
        ItemTemplate(
            id = "item_hearth_buckler",
            name = "Khiên Lò Sưởi",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "+0|+1",
            bonusHealth = 1
        ),
        ItemTemplate(
            id = "item_titan_crest",
            name = "Ấn Ký Khổng Lồ",
            rarity = Rarity.EPIC,
            category = ItemCategory.STAT_KEYWORD,
            description = "+3|+3",
            bonusPower = 3,
            bonusHealth = 3
        ),
        ItemTemplate(
            id = "item_warmog_blessing",
            name = "Giáp Máu Bất Diệt",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "Hồi Phục",
            grantedKeyword = Keyword.REGENERATION
        ),
        ItemTemplate(
            id = "item_mana_vitality",
            name = "Suối Nguồn Sinh Lực",
            rarity = Rarity.EPIC,
            category = ItemCategory.TRIGGER,
            description = "Xuất Trận: Hồi máu Nhà Chính bằng số Năng Lượng hiện tại của bạn.",
            onPlayHealNexusEqualToCurrentMana = true
        ),
        ItemTemplate(
            id = "item_stopwatch",
            name = "Đồng Hồ Ngưng Đọng",
            rarity = Rarity.EPIC,
            category = ItemCategory.TRIGGER,
            description = "Chuyển tốc độ thi triển từ Chậm (Slow) thành Siêu Tốc (Burst).",
            playAtBurstSpeed = true,
            forSpellsOnly = true
        ),
        ItemTemplate(
            id = "item_empty_mana_gem",
            name = "Ngọc Mana",
            rarity = Rarity.RARE,
            category = ItemCategory.ECONOMY,
            description = "Nhận 1 viên ngọc mana trống.",
            forSpellsOnly = true,
            onPlayGainEmptyManaGem = true
        ),
        ItemTemplate(
            id = "item_hextech_fabricator_1",
            name = "Máy Chế Tạo Hextech I",
            rarity = Rarity.COMMON,
            category = ItemCategory.TRIGGER,
            description = "Ban cho đồng minh Mạnh Nhất của bạn 1 vật phẩm Thường ngẫu nhiên trong trận.",
            forSpellsOnly = true,
            onPlayGrantStrongestAllyRandomCommonItem = true
        ),
        ItemTemplate(
            id = "item_poro_snax_spell",
            name = "Bánh Quy Poro",
            rarity = Rarity.RARE,
            category = ItemCategory.TRIGGER,
            description = "Triệu hồi 1 Poro 1|1.",
            forSpellsOnly = true,
            onPlaySummonOneOnePoro = true
        ),
        ItemTemplate(
            id = "item_tear_of_the_goddess",
            name = "Nước Mắt Nữ Thần",
            rarity = Rarity.RARE,
            category = ItemCategory.ECONOMY,
            description = "Giảm 2 tiêu hao.",
            costReduction = 2,
            forSpellsOnly = true
        ),
        ItemTemplate(
            id = "item_phan_chieu_dich_thuc",
            name = "Phản Chiếu Đích Thực",
            rarity = Rarity.EPIC,
            category = ItemCategory.TRIGGER,
            description = "Xuất Trận: Triệu hồi 1 bản sao y hệt của ta.",
            onPlayExactCopy = true
        ),
        ItemTemplate(
            id = "item_bi_kip_phap_su",
            name = "Bí Kíp Pháp Sư",
            rarity = Rarity.RARE,
            category = ItemCategory.ECONOMY,
            description = "Khi ngươi sử dụng 1 bài phép, giảm 1 tiêu hao của ta trong vòng này.",
            forSpellsOnly = true,
            reduceCostPerSpellThisRound = 1
        ),
        ItemTemplate(
            id = "item_day_chuyen_sat_solari",
            name = "Dây Chuyền Sắt Solari",
            rarity = Rarity.COMMON,
            category = ItemCategory.TRIGGER,
            description = "Khi ta được triệu hồi, trao cho ta Lá Chắn.",
            onSummonBarrier = true
        ),
        ItemTemplate(
            id = "item_giap_tam_tham_minh",
            name = "Giáp Tấm Thậm Minh",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "+3|+3, nhưng tăng thêm 1 tiêu hao.",
            bonusPower = 3,
            bonusHealth = 3,
            costReduction = -1
        ),
        ItemTemplate(
            id = "item_riu_nhanh_nhen",
            name = "Rìu Nhanh Nhẹn",
            rarity = Rarity.EPIC,
            category = ItemCategory.STAT_KEYWORD,
            description = "+3|+3.",
            bonusPower = 3,
            bonusHealth = 3
        ),
        ItemTemplate(
            id = "item_ao_da_tan_dinh",
            name = "Áo Da Tán Đinh",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "+1|+1",
            bonusPower = 1,
            bonusHealth = 1
        ),
        ItemTemplate(
            id = "item_da_hien_triet",
            name = "Đá Hiền Triết",
            rarity = Rarity.COMMON,
            category = ItemCategory.TRIGGER,
            description = "Khi triệu hồi: Rút 1 lá bài.",
            onSummonDrawOne = true
        ),
        ItemTemplate(
            id = "item_dao_dung_do",
            name = "Đao Đụng Độ",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "Thách Đấu.",
            grantedKeyword = Keyword.CHALLENGER
        ),
        ItemTemplate(
            id = "item_dai_truong",
            name = "Đại Trượng",
            rarity = Rarity.RARE,
            category = ItemCategory.STAT_KEYWORD,
            description = "Áp Đảo.",
            grantedKeyword = Keyword.OVERWHELM
        ),
        ItemTemplate(
            id = "item_co_hieu_giao_tranh",
            name = "Cờ Hiệu Giao Tranh",
            rarity = Rarity.COMMON,
            category = ItemCategory.TRIGGER,
            description = "Trao +1|+1 cho các đồng minh trong vòng này.",
            forSpellsOnly = true,
            onPlayBuffAlliesRoundPower = 1,
            onPlayBuffAlliesRoundHealth = 1
        ),
        ItemTemplate(
            id = "item_trieu_hoi_huyet_do",
            name = "Triệu Hồi: Huyết Đồ",
            rarity = Rarity.RARE,
            category = ItemCategory.TRIGGER,
            description = "Triệu hồi 1 Huyết Đồ.",
            forSpellsOnly = true,
            onPlaySummonCardId = "card_huyet_do"
        ),
        ItemTemplate(
            id = "item_may_quet_oracle",
            name = "Máy Quét Oracle",
            rarity = Rarity.COMMON,
            category = ItemCategory.TRIGGER,
            description = "Tiên Đoán (Chọn 1 trong 3 lá trong bộ bài để rút ở lượt kế tiếp).",
            forSpellsOnly = true,
            onPlayPredict = true
        ),
        ItemTemplate(
            id = "item_mana_potion_cost",
            name = "Bình Năng Lượng",
            rarity = Rarity.COMMON,
            category = ItemCategory.ECONOMY,
            description = "Giảm 1 tiêu hao.",
            costReduction = 1,
            forSpellsOnly = true
        ),
        ItemTemplate(
            id = "item_quyen_truong_huyet_tu",
            name = "Quyền Trượng Huyết Tự",
            rarity = Rarity.EPIC,
            category = ItemCategory.TRIGGER,
            description = "Hết Vòng Đấu: Gây 1 sát thương lên ta và trao +2|+0.",
            onRoundEndSelfDamage = 1,
            onRoundEndSelfPowerGain = 2
        ),
        ItemTemplate(
            id = "item_thu_thap_cai_ac",
            name = "Thu Thập Cái Ác",
            rarity = Rarity.EPIC,
            category = ItemCategory.TRIGGER,
            description = "Xuất Trận: Gây 3 sát thương lên tất cả đơn vị khác.",
            onPlayDamageAllOtherUnits = 3
        ),
        ItemTemplate(
            id = "item_binh_mau",
            name = "Bình Máu",
            rarity = Rarity.COMMON,
            category = ItemCategory.TRIGGER,
            description = "Xuất Trận: Hồi máu Nhà Chính bằng tiêu hao của ta.",
            forSpellsOnly = true,
            onPlayHealNexusEqualToCardCost = true
        )
    )

    val items: List<ItemTemplate> = (commonMapItems + rareMapItems + epicMapItems + legacyItems).distinctBy { it.id }

    /**
     * Pool vật phẩm có thể nhận/mua trong map (Rương vật phẩm, Cửa hàng, Chọn bài tiếp viện).
     * Bao gồm 19 vật phẩm bậc Thường, 24 vật phẩm bậc Hiếm và 14 vật phẩm bậc Sử Thi.
     */
    val mapItems: List<ItemTemplate> = commonMapItems + rareMapItems + epicMapItems

    val mapChampionChestItemIds: List<String> = listOf(
        "item_dragons_claws",
        "item_quickstrike_blade",
        "item_colossal_phage"
    )

    val relics: List<RelicTemplate>
        get() = RelicCatalog.all

    val powers: List<PowerTemplate> = listOf(
        PowerTemplate("pow_sorcery", "Pháp Thuật", Rarity.RARE, "Đầu Vòng Đấu: Hồi đầy Năng Lượng Phép."),
        PowerTemplate("pow_spellslinger", "Xạ Thủ Phép Thuật", Rarity.COMMON, "Bài phép của bạn giảm 1 tiêu hao."),
        PowerTemplate("pow_wild_inspiration", "Cảm Hứng Hoang Dã", Rarity.COMMON, "Các lá bài được tạo ra của bạn giảm 1 tiêu hao."),
        PowerTemplate("pow_raiding_party", "Băng Cướp Kích", Rarity.COMMON, "Khi gây sát thương lên Nhà Chính địch, ban +1|+1 cho bài quân đầu tiên trên tay."),
        PowerTemplate("pow_enfeebling_strike", "Đòn Đánh Suy Nhược", Rarity.COMMON, "Khi gây sát thương lên bài quân địch, giảm Sức Mạnh của nó bằng lượng sát thương đó."),
        PowerTemplate("pow_vitality", "Sinh Lực Dồi Dào", Rarity.RARE, "Bắt Đầu Trận Đấu & Đầu Vòng Đấu: Hồi 2 Máu cho Nhà Chính."),
        PowerTemplate("pow_manaflow", "Dòng Chảy Năng Lượng Hoàn Mỹ", Rarity.LEGENDARY, "Bắt Đầu Trận Đấu: Nhận +2 ngọc năng lượng (tối đa 10)."),
        PowerTemplate("pow_spell_fury", "Cuồng Nộ Pháp Thuật", Rarity.RARE, "Bài phép và Kỹ Năng của bạn gây thêm 1 sát thương.", spellSkillDamageBonus = 1)
    ) + PowerCatalog.epicPowers

    val huskTemplates: List<CardTemplate> = Keyword.sharablePool.map { kw ->
        CardTemplate(
            id = "card_husk_${kw.name.lowercase()}",
            name = "Yêu Linh ${kw.defaultDisplayName}",
            region = Region.RUNETERRA,
            type = CardType.UNIT,
            cost = 0,
            basePower = 1,
            baseHealth = 1,
            keywords = setOf(Keyword.IMMOBILE, kw),
            impactStacks = if (kw == Keyword.IMPACT) 1 else 0,
            spiritStacks = if (kw == Keyword.SPIRIT) 1 else 0,
            description = "Không thể tấn công hoặc chặn đòn. Khi ra sân 1 đồng minh, tiêu diệt ta để đồng minh đó hấp thụ Máu và ${kw.defaultDisplayName}.",
            subtype = "HUSK",
            isCollectibleReward = false,
            rarity = Rarity.COMMON
        )
    }

    val cards: Map<String, CardTemplate> = listOf(
        // Champions
        CardTemplate(
            id = "card_jinx", name = "Jinx", region = Region.PILTOVER_ZAUN, type = CardType.CHAMPION,
            cost = 4, basePower = 4, baseHealth = 3, keywords = setOf(Keyword.QUICK_ATTACK),
            isChampion = true, levelUpRequirementText = "Hết bài trên tay hoặc dùng 2+ bài phép",
            description = "Tấn Công Nhanh. Thăng Cấp: Gây 4 sát thương lên Nhà Chính địch và tạo Tên Lửa Đạn Đạo Siêu Khủng Khiếp!",
            levelUpPowerBonus = 1, levelUpHealthBonus = 1
        ),
        CardTemplate(
            id = "card_lux", name = "Lux", region = Region.DEMACIA, type = CardType.CHAMPION,
            cost = 5, basePower = 3, baseHealth = 5, keywords = setOf(Keyword.BARRIER),
            isChampion = true, levelUpRequirementText = "Ta đã thấy ngươi sử dụng 6+ năng lượng cho bài phép",
            description = "Lá Chắn. Thăng Cấp: Ta đã thấy ngươi sử dụng 6+ năng lượng cho bài phép. Khi ta thăng cấp, tạo trên tay 1 lá Cầu Vồng Tối Thượng. (Lv2: Mỗi lần ngươi sử dụng 6+ năng lượng cho bài phép, tạo trên tay 1 lá Cầu Vồng Tối Thượng.)",
            levelUpPowerBonus = 1, levelUpHealthBonus = 1
        ),
        CardTemplate(
            id = "card_yasuo", name = "Yasuo", region = Region.IONIA, type = CardType.CHAMPION,
            cost = 4, basePower = 4, baseHealth = 4, keywords = setOf(Keyword.QUICK_ATTACK),
            isChampion = true, levelUpRequirementText = "Làm Choáng 3+ kẻ địch",
            description = "Tấn Công Nhanh. Khi bạn làm Choáng kẻ địch, Yasuo chém nó 2 sát thương (hoặc toàn bộ Sức Mạnh khi Thăng Cấp).",
            levelUpPowerBonus = 1, levelUpHealthBonus = 1
        ),
        CardTemplate(
            id = "card_garen", name = "Garen", region = Region.DEMACIA, type = CardType.CHAMPION,
            cost = 5, basePower = 5, baseHealth = 5, keywords = setOf(Keyword.REGENERATION),
            isChampion = true, levelUpRequirementText = "Ra đòn 2 lần",
            description = "Hồi Phục. Thăng Cấp: Đầu Vòng Đấu: Tập Hợp!",
            levelUpPowerBonus = 1, levelUpHealthBonus = 1, subtype = "ELITE"
        ),
        CardTemplate(
            id = "card_ashe", name = "Ashe", region = Region.FRELJORD, type = CardType.CHAMPION,
            cost = 4, basePower = 5, baseHealth = 3, keywords = setOf(Keyword.BRASH),
            isChampion = true, levelUpRequirementText = "Đóng Băng 3+ kẻ địch",
            description = "Hùng Hổ. Tấn Công: Đóng Băng kẻ địch mạnh nhất. Kẻ địch có 0 Sức Mạnh không thể chặn.",
            levelUpPowerBonus = 1, levelUpHealthBonus = 1, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_anivia", name = "Anivia", region = Region.FRELJORD, type = CardType.CHAMPION,
            cost = 6, basePower = 3, baseHealth = 5, keywords = setOf(Keyword.ELEMENTAL),
            isChampion = true, levelUpRequirementText = "Đạt Khai Sáng",
            description = "Nguyên Tố. Tấn Công: Gây 1 (2 khi Thăng Cấp) sát thương lên tất cả kẻ địch và Nhà Chính của đối thủ. Trăng Trối: Hồi sinh và biến đổi ta thành Trứng Anivia.",
            levelUpPowerBonus = 1, levelUpHealthBonus = 1, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_tryndamere", name = "Tryndamere", region = Region.FRELJORD, type = CardType.CHAMPION,
            cost = 8, basePower = 8, baseHealth = 6, keywords = setOf(Keyword.OVERWHELM),
            isChampion = true, levelUpRequirementText = "Khi ta xuống 0 Máu",
            description = "Áp Đảo. Khi bị hạ gục (xuống 0 Máu), ta lập tức Thăng Cấp thành 9|9 (Áp Đảo, Kiên Cường, Đáng Sợ) thay vì hy sinh.",
            levelUpPowerBonus = 1, levelUpHealthBonus = 3, rarity = Rarity.LEGENDARY
        ),
        // AI Boss Champions & Reinforcement Champions
        CardTemplate(
            id = "card_zed", name = "Zed", region = Region.IONIA, type = CardType.CHAMPION,
            cost = 3, basePower = 3, baseHealth = 2, keywords = setOf(Keyword.QUICK_ATTACK),
            isChampion = true,
            levelUpRequirementText = "Ta đã thấy bản thân hoặc Phân Thân Bóng Tối đồng minh Ra Đòn lên Nhà Chính của đối thủ 2 lần.",
            description = "Đột Kích. Tấn Công: Triệu hồi 1 lá Phân Thân Bóng Tối ở vị trí tấn công với chỉ số của ta.",
            levelUpPowerBonus = 1, levelUpHealthBonus = 1, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_karma", name = "Karma", region = Region.IONIA, type = CardType.CHAMPION,
            cost = 5, basePower = 4, baseHealth = 4, keywords = setOf(Keyword.ATTUNE),
            isChampion = true, description = "Điều Hòa. Cuối Vòng Đấu: Tạo 1 bài phép ngẫu nhiên. Khai Sáng: Nhân đôi bài phép."
        ),
        CardTemplate(
            id = "card_viktor", name = "Viktor", region = Region.PILTOVER_ZAUN, type = CardType.CHAMPION,
            cost = 4, basePower = 2, baseHealth = 4, keywords = setOf(Keyword.AUGMENT),
            isChampion = true, description = "Nâng Cấp. Đầu Vòng Đấu: Tạo Lõi Công Nghệ Nâng Cấp để nhận 1 từ khóa ngẫu nhiên."
        ),
        CardTemplate(
            id = "card_aurelion_sol", name = "Aurelion Sol", region = Region.TARGON, type = CardType.CHAMPION,
            cost = 8, basePower = 8, baseHealth = 8, keywords = setOf(Keyword.FURY, Keyword.SPELLSHIELD),
            isChampion = true, description = "Cuồng Nộ, Khiên Phép. Đầu Vòng Đấu: Khai Khẩn 1 bài quân Thượng Giới."
        ),

        // Tùy tùng
        CardTemplate(
            id = "card_zaunite_urchin", name = "Đứa Trẻ Thành Zaun", region = Region.PILTOVER_ZAUN, type = CardType.UNIT,
            cost = 1, basePower = 2, baseHealth = 1, keywords = setOf(Keyword.AUGMENT),
            description = "Nâng Cấp. Xuất Trận: Rút 1 lá."
        ),
        CardTemplate(
            id = "card_boomcrew_rookie", name = "Tân Binh Đội Bom", region = Region.PILTOVER_ZAUN, type = CardType.UNIT,
            cost = 2, basePower = 1, baseHealth = 3, keywords = setOf(Keyword.IMPACT), impactStacks = 1,
            description = "Khí Lực 1. Tấn Công: Gây 1 sát thương lên Nhà Chính địch."
        ),
        CardTemplate(
            id = "card_sumpworks_mapper", name = "Poro Liều Lĩnh", region = Region.PILTOVER_ZAUN, type = CardType.UNIT,
            cost = 1, basePower = 1, baseHealth = 1, keywords = setOf(Keyword.ELUSIVE),
            description = "Huyền Ảo.", isPoro = true
        ),
        CardTemplate(
            id = "card_ballistic_bot", name = "Người Máy Đạn Đạo", region = Region.PILTOVER_ZAUN, type = CardType.UNIT,
            cost = 2, basePower = 1, baseHealth = 3, keywords = setOf(Keyword.AUGMENT),
            description = "Nâng Cấp. Đầu Vòng Đấu: Tạo 1 Tia Lửa Chóng Tàn (Siêu Tốc: Gây 1 lên Nhà Chính địch)."
        ),
        CardTemplate(
            id = "card_cithria", name = "Cithria Xứ Cloudfield", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 1, basePower = 2, baseHealth = 2, keywords = setOf(Keyword.TOUGH),
            description = "Kiên Cường. Hộ vệ tiên phong đáng tin cậy.", subtype = "ELITE"
        ),
        CardTemplate(
            id = "card_brightsteel_protector", name = "Hộ Vệ Thép Sáng", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 2, basePower = 3, baseHealth = 2, keywords = setOf(Keyword.SHARPSIGHT),
            description = "Tinh Mắt. Xuất Trận: Ban Lá Chắn cho đồng minh mạnh nhất trong vòng này.",
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                allowFewerTargets = true,
                scope = EffectScope.SINGLE_TARGET
            ),
            subtype = "ELITE"
        ),
        CardTemplate(
            id = "card_laurent_protege", name = "Kiếm Sư Laurent", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 3, basePower = 3, baseHealth = 4, keywords = setOf(Keyword.CHALLENGER),
            description = "Thách Đấu.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_radiant_guardian", name = "Vệ Binh Ánh Sáng", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 5, basePower = 4, baseHealth = 5, keywords = setOf(Keyword.TOUGH, Keyword.LIFESTEAL),
            description = "Kiên Cường, Hút Máu. Hồi máu cho Nhà Chính mỗi lần ra đòn."
        ),
        CardTemplate(
            id = "card_greenfang_warden", name = "Vệ Binh Nanh Xanh", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 3, basePower = 2, baseHealth = 2, keywords = setOf(Keyword.SCOUT, Keyword.BARRIER),
            description = "Trinh Sát, Lá Chắn."
        ),
        CardTemplate(
            id = "card_fae_blader", name = "Vũ Công Kiếm Tiên", region = Region.IONIA, type = CardType.UNIT,
            cost = 2, basePower = 1, baseHealth = 3, keywords = setOf(Keyword.QUICK_ATTACK),
            description = "Tấn Công Nhanh. Nhận +2|+0 mỗi khi bạn làm Choáng kẻ địch."
        ),
        CardTemplate(
            id = "card_kinkou_student", name = "Kinkou Sinh Mệnh Kiếm", region = Region.IONIA, type = CardType.UNIT,
            cost = 4, basePower = 2, baseHealth = 3, keywords = setOf(Keyword.ELUSIVE, Keyword.LIFESTEAL),
            description = "Huyền Ảo, Hút Máu."
        ),
        CardTemplate(
            id = "card_shadow_assassin", name = "Sát Thủ Bóng Đêm", region = Region.IONIA, type = CardType.UNIT,
            cost = 3, basePower = 2, baseHealth = 2, keywords = setOf(Keyword.ELUSIVE),
            description = "Huyền Ảo. Xuất Trận: Rút 1 lá."
        ),
        CardTemplate(
            id = "card_solari_soldier", name = "Khiên Binh Solari", region = Region.TARGON, type = CardType.UNIT,
            cost = 2, basePower = 3, baseHealth = 4, keywords = setOf(Keyword.FATED, Keyword.DAYBREAK),
            description = "Định Mệnh. Hừng Đông: Nhận +1|+1 và Thách Đấu."
        ),
        CardTemplate(
            id = "card_petricite_broadwing", name = "Dực Thạch Kháng Ma", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 2, basePower = 0, baseHealth = 3, keywords = setOf(Keyword.FORMIDABLE, Keyword.CHALLENGER),
            description = "Uy Dũng, Thách Đấu. Ra đòn bằng Máu hiện tại."
        ),
        CardTemplate(
            id = "card_void_abomination", name = "Ấu Trùng Hư Không", region = Region.RUNETERRA, type = CardType.UNIT,
            cost = 3, basePower = 3, baseHealth = 3, keywords = setOf(Keyword.EVOLVE, Keyword.SPIRIT), spiritStacks = 1,
            description = "Tiến Hóa, Tinh Linh 1. Nhận +2|+2 khi đạt 6 từ khóa có lợi khác nhau."
        ),
        CardTemplate(
            id = "card_spectral_ironhound", name = "Bóng Ma Tinh Nghịch", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 3, basePower = 2, baseHealth = 3, keywords = setOf(Keyword.FEARSOME),
            description = "Đe Dọa."
        ),
        CardTemplate(
            id = "card_rekindled_knight", name = "Hiệp Sĩ Bất Diệt", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 4, basePower = 3, baseHealth = 3, keywords = setOf(Keyword.DEATHLESS, Keyword.FURY),
            description = "Bất Tử, Cuồng Nộ."
        ),
        CardTemplate(
            id = "card_icevale_archer", name = "Cung Thủ Thung Lũng Băng", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 2, basePower = 3, baseHealth = 1, keywords = setOf(Keyword.BRASH),
            description = "Hùng Hổ. Xuất Trận: Đóng Băng kẻ địch mạnh nhất.",
            effectType = CardEffectType.FROSTBITE_TARGET, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ENEMY,
                targetCount = 0,
                scope = EffectScope.SINGLE_TARGET
            )
        ),
        CardTemplate(
            id = "card_ruthless_raider", name = "Nữ Tặc Tàn Nhẫn", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 2, basePower = 3, baseHealth = 1, keywords = setOf(Keyword.OVERWHELM, Keyword.TOUGH),
            description = "Áp Đảo, Kiên Cường."
        ),
        // Bộ bài Anivia & Các Khổng Lồ Freljord
        CardTemplate(
            id = "card_wild_mystics", name = "Thầy Tu Hoang Dã", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 2, basePower = 2, baseHealth = 2, keywords = setOf(Keyword.OVERWHELM),
            description = "Áp Đảo. Xuất Trận: Tạo 1 lá bài phép Tên Đóng Băng lên tay.",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_mortal_prophet", name = "Tiên Tri Chết Chóc", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 2, basePower = 0, baseHealth = 5, keywords = emptySet(),
            description = "Nếu ta nhận sát thương và sống sót, gây 1 sát thương lên Nhà Chính của đối thủ.",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_guardian_follower", name = "Tùy Tùng Hộ Vệ", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 3, basePower = 4, baseHealth = 5, keywords = setOf(Keyword.CHALLENGER),
            description = "Thách Đấu. Miễn nhiễm sát thương từ bài phép hoặc Kỹ Năng của đồng minh.",
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_flame_eyed_caprine", name = "Hỏa Nhân", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 4, basePower = 3, baseHealth = 2, keywords = setOf(Keyword.TOUGH),
            description = "Kiên Cường. Xuất Trận: Gây 1 sát thương lên Nhà Chính địch và toàn bộ quân địch.",
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_crystal_stormbird", name = "Chim Bão", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 5, basePower = 4, baseHealth = 5, keywords = setOf(Keyword.ELEMENTAL),
            description = "Nguyên Tố. Xuất Trận: Kỹ Năng Nguyên Tố gây 2 sát thương lên TẤT CẢ bài quân khác.",
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_uzgar", name = "Uzgar Cổ Đại", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 8, basePower = 8, baseHealth = 8, keywords = setOf(Keyword.REGENERATION, Keyword.CHALLENGER),
            description = "Hồi Phục, Thách Đấu. Khổng Lồ cổ xưa vùng Freljord.",
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_rhasa", name = "Rhasa Phân Ly", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 8, basePower = 8, baseHealth = 6, keywords = emptySet(),
            description = "Xuất Trận: Tiêu diệt 2 kẻ địch có chỉ số Công thấp nhất trên sân.",
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_rumul", name = "Rumul", region = Region.TARGON, type = CardType.UNIT,
            cost = 8, basePower = 8, baseHealth = 8, keywords = emptySet(),
            description = "Xuất Trận: Ban +0|+4 cho đồng minh có Máu hiện tại cao nhất trên sân.",
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_lost_soul", name = "Linh Hồn Lạc Lối", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 8, basePower = 5, baseHealth = 4, keywords = emptySet(),
            description = "Trăn Trối: Tạo 1 lá Song Kiếm Ác Quỷ lên tay.",
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_twinblade_revenant", name = "Song Kiếm Ác Quỷ", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 4, basePower = 4, baseHealth = 3, keywords = setOf(Keyword.FEARSOME),
            description = "Đáng Sợ. Tạo ra khi Linh Hồn Lạc Lối bị hạ gục.",
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_freljord_titan", name = "Kẻ Lang Thang Vô Định", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 9, basePower = 8, baseHealth = 8, keywords = setOf(Keyword.OVERWHELM, Keyword.TOUGH),
            description = "Áp Đảo, Kiên Cường. Khổng Lồ vùng Freljord.",
            rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_glacial_colossus", name = "Cự Thú Băng Tâm", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 7, basePower = 6, baseHealth = 7, keywords = setOf(Keyword.OVERWHELM),
            description = "Áp Đảo. Khổng Lồ băng hà vĩ đại.",
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_ancient_yeti", name = "Yeti Cổ Đại", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 7, basePower = 5, baseHealth = 6, keywords = setOf(Keyword.OVERWHELM, Keyword.REGENERATION),
            description = "Áp Đảo, Hồi Phục.",
            rarity = Rarity.RARE
        ),

        // Bài Phép
        CardTemplate(
            id = "card_get_excited", name = "Hưng Phấn Tột Độ!", region = Region.PILTOVER_ZAUN, type = CardType.SPELL,
            cost = 3, spellSpeed = SpellSpeed.FAST, keywords = setOf(Keyword.ELEMENTAL),
            description = "Nhanh. Gây 3 sát thương lên 1 bài quân địch hoặc Nhà Chính địch.",
            effectType = CardEffectType.DEAL_DAMAGE_ANY, effectValue = 3,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT_OR_NEXUS,
                targetSide = TargetSide.ANY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            )
        ),
        CardTemplate(
            id = "card_mystic_shot", name = "Phát Bắn Thần Bí", region = Region.PILTOVER_ZAUN, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.FAST,
            description = "Nhanh. Gây 2 sát thương lên Nhà Chính địch hoặc kẻ địch yếu nhất.",
            effectType = CardEffectType.DEAL_DAMAGE_ANY, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT_OR_NEXUS,
                targetSide = TargetSide.ANY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            )
        ),
        CardTemplate(
            id = "card_super_mega_rocket", name = "Tên Lửa Đạn Đạo Siêu Khủng Khiếp!", region = Region.PILTOVER_ZAUN, type = CardType.SPELL,
            cost = 1, spellSpeed = SpellSpeed.SLOW, keywords = setOf(Keyword.FLEETING),
            description = "Chậm, Chóng Tàn. Gây 4 sát thương lên Nhà Chính địch và 2 lên toàn bộ bài quân địch.",
            effectType = CardEffectType.DEAL_DAMAGE_UNIT_AND_NEXUS, effectValue = 4,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ENEMY,
                targetCount = 0,
                scope = EffectScope.ALL_ENEMIES
            ),
            isCollectibleReward = false
        ),
        CardTemplate(
            id = "card_prismatic_barrier", name = "Lá Chắn Lăng Kính", region = Region.DEMACIA, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.BURST,
            description = "Siêu Tốc. Ban Lá Chắn cho đồng minh mạnh nhất vòng này và rút 1 lá.",
            effectType = CardEffectType.GIVE_BARRIER_AND_DRAW, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            )
        ),
        CardTemplate(
            id = "card_golden_aegis", name = "Hoàng Kim Giáp", region = Region.DEMACIA, type = CardType.SPELL,
            cost = 4, spellSpeed = SpellSpeed.SLOW,
            description = "Chậm. Ban Lá Chắn cho 1 đồng minh và kích hoạt Sẵn Sàng Tấn Công (Rally)!",
            effectType = CardEffectType.RALLY_AND_SHIELD, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            )
        ),
        CardTemplate(
            id = "card_final_spark", name = "Cầu Vồng Tối Thượng", region = Region.DEMACIA, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.SLOW, keywords = setOf(Keyword.OVERWHELM, Keyword.FLEETING),
            description = "Chậm, Áp Đảo, Phù Du. Gây 4 sát thương lên 1 kẻ địch. Nếu không có kẻ địch nào, gây 4 sát thương lên Nhà Chính của đối thủ.",
            effectType = CardEffectType.FINAL_SPARK_DAMAGE, effectValue = 4,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                allowFewerTargets = true,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_steel_tempest", name = "Bão Thép", region = Region.IONIA, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.FAST,
            description = "Nhanh. Làm Choáng kẻ địch mạnh nhất.",
            effectType = CardEffectType.STUN_TARGET, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            )
        ),
        CardTemplate(
            id = "card_concussive_palm", name = "Bàn Tay Sấm Sét", region = Region.IONIA, type = CardType.SPELL,
            cost = 4, spellSpeed = SpellSpeed.FAST,
            description = "Nhanh. Làm Choáng 1 kẻ địch và triệu hồi Đuôi Rồng 3|2.",
            effectType = CardEffectType.STUN_TARGET, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            )
        ),
        CardTemplate(
            id = "card_flash_freeze", name = "Đóng Băng Tức Thì", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 3, spellSpeed = SpellSpeed.BURST, keywords = setOf(Keyword.ELEMENTAL),
            description = "Siêu Tốc, Nguyên Tố. Đóng Băng kẻ địch mạnh nhất.",
            effectType = CardEffectType.FROSTBITE_TARGET, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            )
        ),
        CardTemplate(
            id = "card_single_combat", name = "Đấu Tay Đôi", region = Region.DEMACIA, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.FAST,
            description = "Nhanh. Đồng minh mạnh nhất và kẻ địch yếu nhất đánh nhau.",
            effectType = CardEffectType.SINGLE_COMBAT_STRIKE, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT_PAIR,
                targetSide = TargetSide.ALLY_AND_ENEMY,
                targetCount = 2,
                scope = EffectScope.MULTI_TARGET
            )
        ),
        CardTemplate(
            id = "card_time_trick", name = "Thủ Thuật Thời Gian", region = Region.PILTOVER_ZAUN, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.FOCUS,
            description = "Tập Trung. Tiên Đoán và Rút 1 lá.",
            effectType = CardEffectType.PREDICT_DRAW, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.NONE,
                targetCount = 0,
                scope = EffectScope.NONE
            )
        ),
        CardTemplate(
            id = "card_bard_chimes", name = "Mạch Lạc Vũ Trụ", region = Region.TARGON, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.FOCUS,
            description = "Tập Trung. Gieo 3 Chuông vào bộ bài và ban +1|+1 cho đồng minh.",
            effectType = CardEffectType.PLANT_CHIMES, effectValue = 3,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ALLY,
                targetCount = 0,
                scope = EffectScope.ALL_ALLIES
            )
        ),
        CardTemplate(
            id = "card_teemo_puffcaps", name = "Đám Mây Nấm Độc", region = Region.PILTOVER_ZAUN, type = CardType.SPELL,
            cost = 1, spellSpeed = SpellSpeed.BURST,
            description = "Siêu Tốc. Gieo 5 Bẫy Nấm Độc vào bộ bài đối thủ.",
            effectType = CardEffectType.PLANT_PUFFCAPS, effectValue = 5,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ENEMY,
                targetCount = 0,
                scope = EffectScope.NONE
            )
        ),
        CardTemplate(
            id = "card_harsh_winds", name = "Cuồng Phong", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 5, spellSpeed = SpellSpeed.BURST, keywords = setOf(Keyword.ELEMENTAL),
            description = "Siêu Tốc, Nguyên Tố. Đóng Băng tối đa 2 kẻ địch, sau đó rút 1 lá.",
            effectType = CardEffectType.FROSTBITE_TWO, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 2,
                allowFewerTargets = true,
                scope = EffectScope.MULTI_TARGET
            ),
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_anivia_harsh_winds", name = "Anivia: Cuồng Phong", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 5, spellSpeed = SpellSpeed.BURST, keywords = setOf(Keyword.ELEMENTAL),
            description = "Siêu Tốc, Nguyên Tố. Đóng Băng tối đa 2 kẻ địch, sau đó tráo 1 Anivia vào bộ bài.",
            effectType = CardEffectType.ANIVIA_CHAMPION_SPELL, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 2,
                allowFewerTargets = true,
                scope = EffectScope.MULTI_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_frozen_arrow", name = "Tên Đóng Băng", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.BURST, keywords = setOf(Keyword.ELEMENTAL),
            description = "Siêu Tốc, Nguyên Tố. Đóng Băng 1 kẻ địch.",
            effectType = CardEffectType.FROSTBITE_TARGET, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_wings_of_cryophoenix", name = "Đôi Cánh Phượng Hoàng Băng", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 7, spellSpeed = SpellSpeed.SLOW, keywords = setOf(Keyword.ELEMENTAL),
            description = "Chậm, Nguyên Tố. Gây 4 sát thương lên TẤT CẢ bài quân trên sân, NGOẠI TRỪ Anh Hùng và Thầy Tu Hoang Dã.",
            effectType = CardEffectType.WINGS_OF_CRYOPHOENIX, effectValue = 4,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ANY,
                targetCount = 0,
                scope = EffectScope.ALL_UNITS_EXCEPT_FILTER
            ),
            rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_clash_of_giants", name = "Khổng Lồ Chạm Trán", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 13, spellSpeed = SpellSpeed.SLOW, keywords = setOf(Keyword.ELEMENTAL),
            description = "Chậm, Nguyên Tố. Triệu hồi 2 Khổng Lồ ngẫu nhiên. Giảm 1 tiêu hao với mỗi Kỹ Năng hoặc bài phép Nguyên Tố đã dùng (tối đa 10).",
            effectType = CardEffectType.SUMMON_TWO_GIANTS, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ALLY,
                targetCount = 0,
                scope = EffectScope.NONE
            ),
            rarity = Rarity.EPIC
        ),

        // Trang bị & Địa danh
        CardTemplate(
            id = "card_forged_blade", name = "Kích Darkin", region = Region.DEMACIA, type = CardType.EQUIPMENT,
            cost = 2, basePower = 2, baseHealth = 1, keywords = setOf(Keyword.CHALLENGER),
            description = "Trang Bị Darkin. Ban +2|+1 và Thách Đấu cho đồng minh mạnh nhất.",
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            isDarkin = true, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_taarosh", name = "Taarosh", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 10, basePower = 8, baseHealth = 8, keywords = setOf(Keyword.OVERWHELM),
            description = "Darkin, Áp Đảo.", isDarkin = true, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_sun_disc", name = "Đài Quan Sát Hextech", region = Region.PILTOVER_ZAUN, type = CardType.LANDMARK,
            cost = 2, countdownRounds = 2,
            description = "Địa Danh. Đếm Ngược 2: Rút 2 lá và hồi 2 Năng Lượng Phép."
        ),
        CardTemplate(
            id = "card_hextech_observatory", name = "Đài Quan Sát Hextech", region = Region.PILTOVER_ZAUN, type = CardType.LANDMARK,
            cost = 3, countdownRounds = 0,
            description = "Địa Danh. Đầu Vòng Đấu: Nếu bạn có Lượt Tấn Công, rút 1 lá.",
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_buried_sun_disc", name = "Đĩa Mặt Trời Chôn Vùi", region = Region.SHURIMA, type = CardType.LANDMARK,
            cost = 1, countdownRounds = 25,
            description = "Địa Danh. Đếm Ngược 25: Khôi phục Đĩa Mặt Trời và Thăng Cấp các Tướng Shurima. Khi Tướng Shurima Thăng Cấp, đẩy nhanh 10 vòng.",
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_ancient_preparations", name = "Chuẩn Bị Cổ Xưa", region = Region.SHURIMA, type = CardType.LANDMARK,
            cost = 1, countdownRounds = 2,
            description = "Địa Danh. Đếm Ngược 2: Rút 1 lá.",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_hibernating_rockbear", name = "Gấu Đá Ngủ Đông", region = Region.SHURIMA, type = CardType.LANDMARK,
            cost = 2, countdownRounds = 3,
            description = "Địa Danh. Đếm Ngược 3: Triệu hồi 1 Gấu Đá Khổng Lồ (5|4).",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_grumpy_rockbear", name = "Gấu Đá Khổng Lồ", region = Region.SHURIMA, type = CardType.UNIT,
            cost = 5, basePower = 5, baseHealth = 4, keywords = emptySet(),
            description = "Mãnh thú đá cổ đại vùng Shurima.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),

        // Bài Lời Nguyền & Token
        CardTemplate(
            id = "card_curse_shackles", name = "Xiềng Xích", region = Region.SHADOW_ISLES, type = CardType.CURSE,
            cost = 2, spellSpeed = SpellSpeed.FOCUS,
            description = "Lời Nguyền. Dùng để giải thoát đồng minh đang bị Xiềng Xích.",
            effectType = CardEffectType.PURGE_SHACKLES_CURSE,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.NONE,
                targetCount = 0,
                scope = EffectScope.NONE
            ),
            isCollectibleReward = false
        ),
        CardTemplate(
            id = "card_curse_suppression", name = "Áp Chế", region = Region.DEMACIA, type = CardType.CURSE,
            cost = 2, spellSpeed = SpellSpeed.FOCUS,
            description = "Lời Nguyền. Khi còn trên tay, bài phép của bạn tốn thêm 1 tiêu hao. Dùng để hóa giải.",
            effectType = CardEffectType.PURGE_SUPPRESSION_CURSE,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.NONE,
                targetCount = 0,
                scope = EffectScope.NONE
            ),
            isCollectibleReward = false
        ),
        CardTemplate(
            id = "card_curse_terror", name = "Kinh Hoàng", region = Region.SHADOW_ISLES, type = CardType.CURSE,
            cost = 2, spellSpeed = SpellSpeed.FOCUS,
            description = "Lời Nguyền. Giảm -1|-0 lên đồng minh khi còn trên tay. Dùng để hóa giải.",
            effectType = CardEffectType.PURGE_TERROR_CURSE,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.NONE,
                targetCount = 0,
                scope = EffectScope.NONE
            ),
            isCollectibleReward = false
        ),
        CardTemplate(
            id = "card_ignition", name = "Tia Lửa", region = Region.PILTOVER_ZAUN, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.BURST, keywords = setOf(Keyword.FLEETING),
            description = "Siêu Tốc, Chóng Tàn. Gây 1 sát thương lên Nhà Chính địch.",
            effectType = CardEffectType.DEAL_DAMAGE_NEXUS, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.NEXUS,
                targetSide = TargetSide.ENEMY,
                targetCount = 0,
                scope = EffectScope.ENEMY_NEXUS
            ),
            isCollectibleReward = false
        ),
        CardTemplate(
            id = "card_warning_shot", name = "Bắn Cảnh Cáo", region = Region.BILGEWATER, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.BURST, keywords = emptySet(),
            description = "Siêu Tốc. Gây 1 sát thương lên Nhà Chính của đối thủ.",
            effectType = CardEffectType.DEAL_DAMAGE_NEXUS, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.NEXUS,
                targetSide = TargetSide.ENEMY,
                targetCount = 0,
                scope = EffectScope.ENEMY_NEXUS
            ),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_falling_comet", name = "Sao Chổi Rơi", region = Region.TARGON, type = CardType.SPELL,
            cost = 6, spellSpeed = SpellSpeed.SLOW, keywords = emptySet(),
            description = "Chậm. Hủy Diệt 1 bài quân hoặc Địa Danh.",
            effectType = CardEffectType.FALLING_COMET_OBLITERATE, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ANY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            subtype = "CELESTIAL", isCollectibleReward = false
        ),
        CardTemplate(
            id = "card_tail_of_the_dragon", name = "Đuôi Rồng", region = Region.IONIA, type = CardType.UNIT,
            cost = 3, basePower = 3, baseHealth = 2, keywords = setOf(Keyword.ATTUNE),
            description = "Điều Hòa. Được triệu hồi từ Bàn Tay Sấm Sét.",
            isCollectibleReward = false
        ),
        CardTemplate(
            id = "card_eggnivia", name = "Trứng Anivia", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 1, basePower = 0, baseHealth = 2, keywords = emptySet(),
            description = "Đầu Vòng Đấu: Nếu đạt Khai Sáng, hồi sinh thành Anivia đúng cấp độ lúc chết với chỉ số gốc.",
            isCollectibleReward = false
        ),
        CardTemplate(
            id = "skill_glacial_storm", name = "Bão Băng Giá", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.SKILL, keywords = setOf(Keyword.ELEMENTAL),
            description = "Kỹ Năng Nguyên Tố. Gây sát thương lên tất cả kẻ địch và Nhà Chính địch.",
            effectType = CardEffectType.GLACIAL_STORM_SKILL, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ENEMY,
                targetCount = 0,
                scope = EffectScope.ALL_ENEMIES
            ),
            isCollectibleReward = false
        ),
        CardTemplate(
            id = "skill_cannon_barrage", name = "Mưa Đại Bác", region = Region.BILGEWATER, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.SKILL, keywords = emptySet(),
            description = "Kỹ Năng: Gây 2 sát thương lên 1 kẻ địch ngẫu nhiên. Nếu không còn kẻ địch đó, gây 1 sát thương lên Nhà Chính của đối thủ.",
            effectType = CardEffectType.CANNON_BARRAGE_SKILL, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ENEMY,
                targetCount = 0,
                scope = EffectScope.RANDOM_UNIT
            ),
            isCollectibleReward = false
        ),
        // --- QUẦN ĐẢO BÓNG ĐÊM (MAP 5★ FIORA & VIEGO) ---
        CardTemplate(
            id = "card_battle_chef", name = "Đầu Bếp Chiến Trường", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 2, basePower = 1, baseHealth = 3, keywords = setOf(Keyword.SUPPORT),
            description = "Hỗ Trợ: Ban +2|+2 cho đồng minh được hỗ trợ trong vòng này.",
            supportPowerBonus = 2, supportHealthBonus = 2,
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_vanguard_defender", name = "Binh Tiên Phong", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 3, basePower = 2, baseHealth = 2, keywords = setOf(Keyword.CHALLENGER),
            description = "Thách Đấu. Khi đồng minh khác được triệu hồi, ban cho ta +1|+1.",
            subtype = "ELITE",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_frenzied_skitterer", name = "Nhện Điên Cuồng", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 3, basePower = 3, baseHealth = 3, keywords = setOf(Keyword.FEARSOME),
            description = "Đáng Sợ. Xuất Trận: Ban +1|+0 cho các Nhện đồng minh khác và giảm -1|-0 kẻ địch trong vòng này.",
            subtype = "SPIDER",
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_arachnoid_horror", name = "Nhện Đáng Sợ", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 2, basePower = 3, baseHealth = 2, keywords = setOf(Keyword.FEARSOME),
            description = "Đáng Sợ.",
            subtype = "SPIDER",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_crawling_sensation", name = "Cảm Giác Kỳ Lạ", region = Region.SHADOW_ISLES, type = CardType.SPELL,
            cost = 1, spellSpeed = SpellSpeed.SLOW,
            description = "Triệu hồi 2 Nhện (1|1).",
            effectType = CardEffectType.SUMMON_SPIDERS, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ALLY,
                targetCount = 0,
                scope = EffectScope.NONE
            ),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_skittering_recluse", name = "Quái Thú Chết Chóc", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 3, basePower = 2, baseHealth = 2, keywords = setOf(Keyword.FEARSOME),
            description = "Đáng Sợ. Xuất Trận (Kỹ Năng): Gây 1 sát thương lên tất cả kẻ địch và Nhà Chính địch.",
            subtype = "SPIDER",
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "skill_skittering_recluse", name = "Nọc Độc Quái Thú", region = Region.SHADOW_ISLES, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.SKILL,
            description = "Kỹ Năng: Gây 1 sát thương lên tất cả kẻ địch và Nhà Chính địch.",
            effectType = CardEffectType.SKITTERING_RECLUSE_SKILL, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ENEMY,
                targetCount = 0,
                scope = EffectScope.ALL_ENEMIES
            ),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_evershade_stalker", name = "Bóng Đêm Bao Trùm", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 5, basePower = 4, baseHealth = 3, keywords = setOf(Keyword.ELUSIVE, Keyword.NIGHTFALL),
            description = "Huyền Ảo. Chạng Vạng: Triệu hồi 1 bản sao Cảm Tử của Quái Thú Chết Chóc (không kích hoạt Kỹ Năng).",
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_old_timer", name = "Lão Ngư Vô Lo", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 2, basePower = 2, baseHealth = 1, keywords = emptySet(),
            description = "Khi chết: Triệu hồi 1 Hiểm Họa Biển Sâu (4|4) có Cảm Tử.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_abyssal_horror", name = "Hiểm Họa Biển Sâu", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 4, basePower = 4, baseHealth = 4, keywords = setOf(Keyword.EPHEMERAL),
            description = "Cảm Tử.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_ephemeral_copy_spell", name = "Phân Thân Hư Ảnh", region = Region.SHADOW_ISLES, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.FAST,
            description = "Triệu hồi 1 bản sao Cảm Tử 1|1 của 1 đồng minh.",
            effectType = CardEffectType.SUMMON_EPHEMERAL_COPY_1_1,
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_antler_hound", name = "Nai Sừng", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 2, basePower = 3, baseHealth = 2, keywords = setOf(Keyword.SCOUT),
            description = "Trinh Sát.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_fiora", name = "Fiora", region = Region.DEMACIA, type = CardType.CHAMPION,
            cost = 4, basePower = 6, baseHealth = 6, keywords = setOf(Keyword.CHALLENGER),
            description = "Thách Đấu. Khi tiêu diệt 2 kẻ địch: Thăng Cấp. Khi tiêu diệt 4 kẻ địch: Lập tức phá hủy Nhà Chính đối phương.",
            isChampion = true,
            levelUpRequirementText = "Tiêu diệt 2 kẻ địch để Thăng Cấp; tiêu diệt 4 kẻ địch để lập tức thắng trận.",
            levelUpPowerBonus = 1, levelUpHealthBonus = 1,
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_riposte", name = "Phản Đòn Của Fiora", region = Region.DEMACIA, type = CardType.SPELL,
            cost = 4, spellSpeed = SpellSpeed.BURST,
            description = "Ban Lá Chắn và +3|+0 cho 1 đồng minh trong vòng này.",
            effectType = CardEffectType.RIPOSTE_BUFF, effectValue = 3,
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET),
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_rangers_resolve", name = "Quyết Tâm Của Viễn Binh", region = Region.DEMACIA, type = CardType.SPELL,
            cost = 1, spellSpeed = SpellSpeed.BURST,
            description = "Ban Kiên Cường cho toàn bộ đồng minh trong vòng này.",
            effectType = CardEffectType.RANGERS_RESOLVE_BUFF,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ALLY,
                targetCount = 0,
                scope = EffectScope.ALL_ALLIES
            ),
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_soul_shepherd", name = "Kẻ Dẫn Dắt Linh Hồn", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 2, basePower = 2, baseHealth = 3, keywords = emptySet(),
            description = "Khi triệu hồi 1 đồng minh Cảm Tử, ban cho nó +1|+1.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_shark_chariot", name = "Cá Mập Chiến Xa", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 2, basePower = 3, baseHealth = 1, keywords = setOf(Keyword.EPHEMERAL, Keyword.CANT_BLOCK),
            description = "Cảm Tử, Không Thể Chặn Đòn. Khi một đồng minh Cảm Tử tấn công, hồi sinh ta từ nghĩa địa đang tham gia tấn công.",
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_stygian_onlooker", name = "Điểu Styx", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 1, basePower = 2, baseHealth = 1, keywords = setOf(Keyword.FEARSOME, Keyword.NIGHTFALL),
            description = "Đáng Sợ. Chạng Vạng: Ban cho ta +2|+0 trong vòng này.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_pesky_specter", name = "Ma Phiền Toái", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 0, basePower = 2, baseHealth = 2, keywords = setOf(Keyword.EPHEMERAL),
            description = "Cảm Tử. Khi chết: Tạo 2 bản sao của ta vào bộ bài đối thủ.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_stirred_spirits", name = "Linh Hồn Say Xỉn", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 1, basePower = 2, baseHealth = 1, keywords = setOf(Keyword.EPHEMERAL, Keyword.SUPPORT),
            description = "Cảm Tử. Hỗ Trợ: Ban +2|+0 và Cảm Tử cho đồng minh được hỗ trợ trong vòng này.",
            supportPowerBonus = 2, supportKeyword = Keyword.EPHEMERAL,
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_laurent_bladekeeper", name = "Người Giữ Gươm Laurent", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 4, basePower = 5, baseHealth = 4, keywords = emptySet(),
            description = "Xuất Trận: Ban +2|+2 cho 1 đồng minh.",
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_badgerbear", name = "Gấu", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 3, basePower = 4, baseHealth = 6, keywords = emptySet(),
            description = "Mãnh thú rừng sâu Demacia.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_tiana_crownguard", name = "Tiana", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 8, basePower = 8, baseHealth = 8, keywords = setOf(Keyword.TOUGH),
            description = "Kiên Cường. Khi triệu hồi: Ban Kiên Cường cho cả đội.",
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_tough_poro", name = "Poro Kiên Cường", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 1, basePower = 1, baseHealth = 1, keywords = setOf(Keyword.TOUGH),
            description = "Kiên Cường.", isPoro = true,
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_dawnspeakers", name = "Speaker", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 3, basePower = 1, baseHealth = 4, keywords = emptySet(),
            description = "Kết Thúc Vòng Đấu: Nếu có đồng minh hy sinh trong vòng, ban +1|+1 cho đồng minh mạnh nhất.",
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_fleetfeather_tracker", name = "Đại Bàng Trinh Sát", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 1, basePower = 2, baseHealth = 1, keywords = emptySet(),
            description = "Khi đồng minh được triệu hồi, trao cho ta Thách Đấu nếu ta đang ở trên sân.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_viego", name = "Viego", region = Region.SHADOW_ISLES, type = CardType.CHAMPION,
            cost = 6, basePower = 6, baseHealth = 6,
            keywords = setOf(Keyword.FEARSOME),
            description = "Đáng Sợ. Mỗi vòng, lần đầu đồng minh khác hy sinh, triệu hồi 1 Màn Sương Xâm Chiếm. Lv2 Đầu Vòng: Chiếm vĩnh viễn kẻ địch mạnh nhất (hoặc tiêu diệt nếu là Anh Hùng).",
            isChampion = true,
            levelUpRequirementText = "Ta đã thấy các đồng minh hy sinh có tổng cộng 20+ Sức Mạnh.",
            levelUpPowerBonus = 1, levelUpHealthBonus = 2,
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_despair", name = "Tuyệt Vọng Của Viego", region = Region.SHADOW_ISLES, type = CardType.SPELL,
            cost = 4, spellSpeed = SpellSpeed.SLOW,
            description = "Gây sát thương lên Nhà Chính địch bằng Sức Mạnh của 1 đồng minh, sau đó tiêu diệt đồng minh đó.",
            effectType = CardEffectType.VIEGO_DESPAIR,
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET),
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_encroaching_mist", name = "Màn Sương Xâm Chiếm", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 1, basePower = 1, baseHealth = 1,
            keywords = setOf(Keyword.EPHEMERAL),
            description = "Cảm Tử. Khi được triệu hồi: Ban +1|+1 cho Viego và mọi Màn Sương Xâm Chiếm ở mọi nơi.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_spiderling", name = "Nhện", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 1, basePower = 1, baseHealth = 1, keywords = emptySet(),
            description = "Nhện con Quần Đảo Bóng Đêm.",
            subtype = "SPIDER",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_hapless_aristocrat", name = "Quý Tộc", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 1, basePower = 2, baseHealth = 1, keywords = emptySet(),
            description = "Khi chết: Triệu hồi 1 Nhện (1/1).",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_fading_icon", name = "Biểu Tượng Phai Nhạt", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 2, basePower = 3, baseHealth = 1, keywords = emptySet(),
            description = "Khi được triệu hồi: Triệu hồi 1 Nhện (1/1).",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_camavoran_soldier", name = "Chiến Binh Camavor", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 3, basePower = 4, baseHealth = 4, keywords = emptySet(),
            description = "Khi ra sân: Triệu hồi 1 Màn Sương Xâm Chiếm.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_black_spear_custom", name = "Bàn Tay Chết Chóc", region = Region.SHADOW_ISLES, type = CardType.SPELL,
            cost = 3, spellSpeed = SpellSpeed.FAST,
            description = "Chọn 1 đồng minh để hy sinh, sau đó chọn 1 kẻ địch để gây 5 sát thương.",
            effectType = CardEffectType.SACRIFICE_DAMAGE, effectValue = 5,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT_PAIR,
                targetSide = TargetSide.ALLY_AND_ENEMY,
                targetCount = 2,
                scope = EffectScope.MULTI_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_camavoran_dragon", name = "Rồng Camavor", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 4, basePower = 6, baseHealth = 6,
            keywords = setOf(Keyword.OVERWHELM, Keyword.FEARSOME),
            description = "Rồng, Áp Đảo, Đáng Sợ. Phải hy sinh 1 đồng minh để ra sân. Khi tiêu diệt kẻ địch, hút 1 máu từ Nhà Chính đối phương.",
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            requiresAllySacrificeOnPlay = true,
            isDragon = true,
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_possession", name = "Chiếm Hữu", region = Region.SHADOW_ISLES, type = CardType.SPELL,
            cost = 5, spellSpeed = SpellSpeed.SLOW,
            description = "Cướp 1 bài quân của đối phương trong vòng này.",
            effectType = CardEffectType.POSSESS_UNIT, effectValue = 0,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_invasive_hydravine", name = "Quái Cây", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 7, basePower = 9, baseHealth = 8,
            keywords = setOf(Keyword.FEARSOME),
            description = "Đáng Sợ. Khi ra sân hoặc Bắt Đầu Vòng Đấu, triệu hồi 1 Màn Sương Xâm Chiếm.",
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        // --- BỔ SUNG CHO 55 POWER SỬ THI ---
        CardTemplate(
            id = "card_renekton", name = "Renekton", region = Region.SHURIMA, type = CardType.CHAMPION,
            cost = 4, basePower = 4, baseHealth = 4, keywords = setOf(Keyword.OVERWHELM),
            isChampion = true, levelUpRequirementText = "Gây 12+ sát thương",
            description = "Áp Đảo. Tấn Công: Nhận +2|+1 khi Thăng Cấp.",
            levelUpPowerBonus = 1, levelUpHealthBonus = 1,
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_azir", name = "Azir", region = Region.SHURIMA, type = CardType.CHAMPION,
            cost = 3, basePower = 1, baseHealth = 5, keywords = emptySet(),
            isChampion = true, levelUpRequirementText = "Triệu hồi 10+ đồng minh hoặc Địa Danh",
            description = "Khi đồng minh tấn công, triệu hồi 1 Lính Cát (1|1, Cảm Tử) đang tấn công.",
            levelUpPowerBonus = 1, levelUpHealthBonus = 1,
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_nasus", name = "Nasus", region = Region.SHURIMA, type = CardType.CHAMPION,
            cost = 6, basePower = 2, baseHealth = 2, keywords = setOf(Keyword.FEARSOME),
            isChampion = true, levelUpRequirementText = "Đã tiêu diệt kẻ địch (10+ Sức Mạnh)",
            description = "Đáng Sợ. Có +1|+1 với mỗi kẻ địch bạn đã tiêu diệt trong trận. Thăng Cấp: Nhận Khiên Phép.",
            levelUpPowerBonus = 1, levelUpHealthBonus = 1,
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_galio", name = "Galio", region = Region.DEMACIA, type = CardType.CHAMPION,
            cost = 7, basePower = 0, baseHealth = 8, keywords = setOf(Keyword.FORMIDABLE, Keyword.SPELLSHIELD),
            isChampion = true, levelUpRequirementText = "Đồng minh có tổng 25+ Máu",
            description = "Uy Dũng, Khiên Phép. Xuất Trận: Ban +0|+3 cho đồng minh.",
            levelUpPowerBonus = 0, levelUpHealthBonus = 4,
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_sand_soldier", name = "Lính Cát", region = Region.SHURIMA, type = CardType.UNIT,
            cost = 1, basePower = 1, baseHealth = 1, keywords = setOf(Keyword.EPHEMERAL),
            description = "Cảm Tử. Khi tấn công, gây 1 sát thương lên Nhà Chính địch.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_sapling", name = "Chồi Non", region = Region.SHADOW_ISLES, type = CardType.UNIT,
            cost = 1, basePower = 2, baseHealth = 1, keywords = setOf(Keyword.CHALLENGER, Keyword.EPHEMERAL),
            description = "Thách Đấu, Phù Du.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_caustic_cask", name = "Thùng Thuốc Độc", region = Region.PILTOVER_ZAUN, type = CardType.UNIT,
            cost = 0, basePower = 0, baseHealth = 1, keywords = setOf(Keyword.EPHEMERAL),
            description = "Phù Du. Trăn Trối: Gây 1 sát thương lên cả 2 Nhà Chính.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_lonely_poro", name = "Poro Cô Đơn", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 1, basePower = 1, baseHealth = 1, keywords = emptySet(),
            description = "Poro nhỏ bé vùng Freljord.", isPoro = true,
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_nimble_poro", name = "Poro Nhanh Nhẹn", region = Region.IONIA, type = CardType.UNIT,
            cost = 1, basePower = 1, baseHealth = 1, keywords = setOf(Keyword.QUICK_ATTACK),
            description = "Tấn Công Nhanh.", isPoro = true,
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_animated_spell", name = "Phép Thuật Hoạt Hóa", region = Region.RUNETERRA, type = CardType.UNIT,
            cost = 1, basePower = 1, baseHealth = 1, keywords = emptySet(),
            description = "Đơn vị được hoạt hóa từ bài phép.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_hex_core_upgrade", name = "Lõi Công Nghệ Nâng Cấp", region = Region.PILTOVER_ZAUN, type = CardType.SPELL,
            cost = 1, spellSpeed = SpellSpeed.BURST,
            description = "Siêu Tốc. Ban 1 từ khóa có lợi ngẫu nhiên cho đồng minh.",
            effectType = CardEffectType.BUFF_ALLIES_STATS, effectValue = 0,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ALLY,
                targetCount = 0,
                scope = EffectScope.ALL_ALLIES
            ),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_cythria_the_bold", name = "Cithria Hùng Mạnh", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 6, basePower = 6, baseHealth = 6, keywords = setOf(Keyword.FEARSOME),
            description = "Đáng Sợ. Khi tấn công, ban +1|+1 và Đáng Sợ cho đồng minh khác.",
            subtype = "ELITE", rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_scarmother_vrynna", name = "Vrynna Mẹ Sẹo", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 6, basePower = 3, baseHealth = 8, keywords = setOf(Keyword.OVERWHELM),
            description = "Áp Đảo. Chiến binh bất khuất phương Bắc.",
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_windfarer_hatchling", name = "Rồng Gió Non", region = Region.IONIA, type = CardType.UNIT,
            cost = 7, basePower = 4, baseHealth = 2, keywords = setOf(Keyword.ELUSIVE),
            description = "Huyền Ảo. Xuất Trận: Ban +2|+2 cho đồng minh trong vòng này.",
            rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_breakout", name = "Vượt Ngục!", region = Region.RUNETERRA, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.FOCUS,
            description = "Tập Trung. Ban +2|+0 và Áp Đảo cho toàn bộ đồng minh trong vòng này.",
            effectType = CardEffectType.BREAKOUT_EFFECT, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ALLY,
                targetCount = 0,
                scope = EffectScope.ALL_ALLIES
            ),
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_astral_diffusion", name = "Khuếch Tán Tinh Tú", region = Region.TARGON, type = CardType.SPELL,
            cost = 5, spellSpeed = SpellSpeed.SLOW,
            description = "Chậm. Ban +2|+2 và 1 từ khóa ngẫu nhiên cho toàn bộ đồng minh.",
            effectType = CardEffectType.ASTRAL_DIFFUSION_EFFECT, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ALLY,
                targetCount = 0,
                scope = EffectScope.ALL_ALLIES
            ),
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_stance_swap", name = "Đổi Thế Võ", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 3, spellSpeed = SpellSpeed.SLOW,
            description = "Chậm. Chọn 1 đồng minh để ban +2|+2 và Áp Đảo.",
            effectType = CardEffectType.STANCE_SWAP_EFFECT, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.COMMON
        ),
        // --- BỘ BÀI KHỞI ĐẦU TRYNDAMERE ---
        CardTemplate(
            id = "card_tryndamere_battle_fury", name = "Tryndamere: Cuồng Nộ Chiến Trường", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 8, spellSpeed = SpellSpeed.BURST,
            description = "Siêu Tốc. Ban +8|+4 cho 1 đồng minh. Tạo 1 lá Tryndamere trong bộ bài.",
            effectType = CardEffectType.TRYNDAMERE_CHAMPION_SPELL, effectValue = 8,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_elixir_of_iron", name = "Dược Phẩm Cứng Cáp", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 1, spellSpeed = SpellSpeed.BURST,
            description = "Siêu Tốc. Trao +0|+2 cho 1 đồng minh trong vòng này. Ban +1|+1 cho lá gần nhất trong bộ bài.",
            effectType = CardEffectType.ELIXIR_OF_IRON, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_plucky_poro", name = "Poro Lè Lưỡi", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 1, basePower = 1, baseHealth = 3, keywords = emptySet(),
            description = "Cường hóa (gốc 1|3): Khi được ban bất kỳ chỉ số nào, nhận Hồi Phục, Áp Đảo và Kiên Cường.",
            isPoro = true, subtype = "PORO", rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_phong_han", name = "Phong Hàn", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.BURST,
            keywords = setOf(Keyword.ELEMENTAL),
            description = "Siêu Tốc • Nguyên Tố. Trao Đóng Băng và Kích Động cho 1 kẻ địch trong vòng này. Triệu hồi 1 Poro 1|1.",
            effectType = CardEffectType.PHONG_HAN, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_yadulsk_snowdog", name = "Chó Tuyết Yadulsk", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 2, basePower = 2, baseHealth = 3, keywords = setOf(Keyword.BARRIER),
            description = "Lá Chắn. Khi ta được triệu hồi, nhận Lá Chắn. Tấn Công: Ban +1|+1 cho 2 đồng minh gần nhất trong bộ bài.",
            subtype = "DOG", rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_ruthless_boar", name = "Lợn Rừng Sát Thủ", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 3, basePower = 3, baseHealth = 2, keywords = setOf(Keyword.CHALLENGER),
            description = "Thách Đấu. Trăng Trối: Nhận 1 ngọc năng lượng rỗng.",
            subtype = "BOAR", rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_mighty_poro", name = "Poro Hùng Dũng", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 3, basePower = 3, baseHealth = 3, keywords = setOf(Keyword.OVERWHELM),
            description = "Áp Đảo.",
            isPoro = true, subtype = "PORO", rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_avarosan_hearthguard", name = "Hỏa Bình Avarosa", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 5, basePower = 5, baseHealth = 5, keywords = setOf(Keyword.OVERWHELM),
            description = "Áp Đảo. Khi ta được triệu hồi, ban +1|+1 cho các đồng minh trong bộ bài.",
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_glacial_saurian", name = "Thần Lằn Băng Giá", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 4, basePower = 5, baseHealth = 4, keywords = setOf(Keyword.OVERWHELM),
            description = "Áp Đảo. Khi ta được triệu hồi, ban +1|+1 cho 3 đồng minh gần nhất trong bộ bài. Nếu 1 đồng minh có nhóm bài phụ khác ta, rút một trong những bài quân đó.",
            subtype = "REPTILE", rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_call_to_arms", name = "Lệnh Nhập Ngũ", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 5, spellSpeed = SpellSpeed.FOCUS,
            description = "Tập Trung. Chọn 1 lá bất kỳ trên tay để Thổi Bay (tráo vào bộ bài), sau đó rút ngẫu nhiên 1 bài quân trong bộ bài triệu hồi lên sân (không rút phép).",
            effectType = CardEffectType.CALL_TO_ARMS_EFFECT, effectValue = 1,
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        // --- BỘ BÀI KHỞI ĐẦU TAHM KENCH ---
        CardTemplate(
            id = "card_tahm_kench", name = "Tahm Kench", region = Region.BILGEWATER, type = CardType.CHAMPION,
            cost = 4, basePower = 2, baseHealth = 6, keywords = emptySet(),
            isChampion = true,
            levelUpRequirementText = "Ta đã Bắt Giữ 3+ bài quân. Khi thăng cấp, ta sẽ Hủy Diệt mọi kẻ địch đang bị Bắt Giữ và thả tất cả đồng minh.",
            description = "Khi ta được triệu hồi hoặc Bắt Đầu Vòng Đấu: Tạo trên tay 1 lá Khẩu Vị Lạ Kỳ.",
            levelUpPowerBonus = 1, levelUpHealthBonus = 1, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_acquired_taste", name = "Khẩu Vị Lạ Kỳ", region = Region.BILGEWATER, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.SLOW,
            keywords = setOf(Keyword.FLEETING),
            description = "Phù Du. Tahm Kench nuốt chửng một bài quân đối thủ. Nó sẽ Ra Đòn đánh hắn, sau đó hắn Bắt Giữ nó.",
            effectType = CardEffectType.ACQUIRED_TASTE_CAPTURE,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_crusty_codger", name = "Bọ Cạp Quyền Anh", region = Region.BILGEWATER, type = CardType.UNIT,
            cost = 1, basePower = 2, baseHealth = 4, keywords = setOf(Keyword.QUICK_ATTACK, Keyword.SUPPORT),
            supportPowerBonus = 1, supportHealthBonus = 1,
            description = "Tấn Công Nhanh, Hỗ Trợ: Ban +1|+1 cho đồng minh được hỗ trợ trong vòng này. Xuất Trận: Gây 2 sát thương lên ta.",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_health_potion", name = "Bình Máu", region = Region.IONIA, type = CardType.SPELL,
            cost = 1, spellSpeed = SpellSpeed.BURST,
            description = "Siêu Tốc. Hồi 3 máu cho 1 đồng minh hoặc Nhà Chính, và ban vĩnh viễn +2|+2 cho đồng minh có Sức Mạnh cao nhất.",
            effectType = CardEffectType.HEAL_ALLY_OR_NEXUS, effectValue = 3,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT_OR_NEXUS,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_boxtopus", name = "Bạch Tuộc Đấm Bốc", region = Region.BILGEWATER, type = CardType.UNIT,
            cost = 2, basePower = 3, baseHealth = 4, keywords = setOf(Keyword.CHALLENGER, Keyword.SPELLSHIELD),
            description = "Thách Đấu, Khiên Phép. Xuất Trận: Gây 3 sát thương lên ta.",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_bayou_brunch", name = "Miệng Rộng", region = Region.BILGEWATER, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.SLOW,
            description = "Chậm. 1 đồng minh Bắt Giữ 1 đồng minh khác và nhận chỉ số của đồng minh bị Bắt Giữ.",
            effectType = CardEffectType.BAYOU_BRUNCH_CAPTURE,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 2,
                scope = EffectScope.MULTI_TARGET
            ),
            isCollectibleReward = true, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_tahm_kench_bayou_brunch", name = "Miệng Rộng Của Tahm Kench", region = Region.BILGEWATER, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.SLOW,
            description = "Chậm. 1 đồng minh Bắt Giữ 1 đồng minh khác và nhận chỉ số của đồng minh bị bắt giữ. Tạo 1 lá Tahm Kench trong bộ bài.",
            effectType = CardEffectType.BAYOU_BRUNCH_CAPTURE,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 2,
                scope = EffectScope.MULTI_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_wandering_water_spirit", name = "Thủy Linh Lãng Du", region = Region.BILGEWATER, type = CardType.UNIT,
            cost = 3, basePower = 5, baseHealth = 4, keywords = setOf(Keyword.ATTUNE),
            description = "Hòa Hợp.",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_lounging_lizard", name = "Thằn Lằn Lịch Lãm", region = Region.BILGEWATER, type = CardType.UNIT,
            cost = 3, basePower = 3, baseHealth = 5, keywords = setOf(Keyword.ELUSIVE),
            description = "Huyền Ảo. Bắt Đầu Vòng Đấu: Gây 2 sát thương lên ta; nếu ta còn sống, nhận +1 Năng Lượng.",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_razorscale_hunter", name = "Thợ Săn Vảy Sắt", region = Region.BILGEWATER, type = CardType.UNIT,
            cost = 5, basePower = 6, baseHealth = 6, keywords = setOf(Keyword.SCOUT, Keyword.REGENERATION),
            description = "Trinh Sát, Hồi Phục. Xuất Trận: Ban Kích Động cho 1 kẻ địch.",
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                allowFewerTargets = true,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_citrus_courier", name = "Người Giao Cam", region = Region.BILGEWATER, type = CardType.UNIT,
            cost = 4, basePower = 6, baseHealth = 5, keywords = emptySet(),
            description = "Cướp Bóc: Hồi 3 máu cho đồng minh và Nhà Chính, sau đó Tập Hợp.",
            rarity = Rarity.RARE
        ),
        // --- TOKEN SINH SẢN & BÀI QUÂN RỒNG CHO VẬT PHẨM HIẾM ---
        CardTemplate(
            id = "card_tentacle", name = "Xúc Tu", region = Region.BILGEWATER, type = CardType.UNIT,
            cost = 1, basePower = 1, baseHealth = 1, keywords = emptySet(),
            description = "Xúc Tu được tạo ra từ cơ chế Sinh Sản.",
            subtype = "TENTACLE",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_dragon_chow", name = "Mồi Của Rồng", region = Region.TARGON, type = CardType.UNIT,
            cost = 1, basePower = 0, baseHealth = 3, keywords = emptySet(),
            description = "Sinh vật nhỏ thuộc họ Rồng.",
            isDragon = true,
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_hatchling_dragon", name = "Rồng Con", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 2, basePower = 2, baseHealth = 2, keywords = setOf(Keyword.FURY),
            description = "Cuồng Nộ.",
            isDragon = true,
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_wounded_whiteflame", name = "Bạch Viêm Long", region = Region.TARGON, type = CardType.UNIT,
            cost = 3, basePower = 2, baseHealth = 4, keywords = setOf(Keyword.FURY, Keyword.FATED),
            description = "Cuồng Nộ, Định Mệnh.",
            isDragon = true,
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_shrieking_dragon", name = "Rồng Hét Gió", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 5, basePower = 4, baseHealth = 5, keywords = setOf(Keyword.FURY, Keyword.CHALLENGER),
            description = "Cuồng Nộ, Thách Đấu.",
            isDragon = true,
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        // --- BỘ BÀI KHỞI ĐẦU LUX ---
        CardTemplate(
            id = "card_lux_prismatic_barrier", name = "Lăng Kính Phòng Hộ Của Lux", region = Region.DEMACIA, type = CardType.SPELL,
            cost = 3, spellSpeed = SpellSpeed.BURST,
            description = "Siêu Tốc. Trao Lá Chắn cho 1 đồng minh trong vòng này. Tạo 1 lá Lux trong bộ bài.",
            effectType = CardEffectType.LUX_CHAMPION_SPELL, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_mageseeker_conservator", name = "Tầm Pháp Hộ Vệ", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 1, basePower = 1, baseHealth = 1, keywords = emptySet(),
            description = "Trăng Trối: Tạo trên tay 1 bài phép 6+ tiêu hao ngẫu nhiên không thuộc Demacia.",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_lux_brightsteel_protector", name = "Vệ Binh Giáp Sắt", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 2, basePower = 2, baseHealth = 1, keywords = emptySet(),
            description = "Xuất Trận: Trao Lá Chắn cho 1 đồng minh trong vòng này.",
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                allowFewerTargets = true,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_mageseeker_persuader", name = "Tầm Pháp Thuyết Giả", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 2, basePower = 3, baseHealth = 2, keywords = emptySet(),
            description = "Ban cho ta +1|+1 và Thách Đấu nếu ngươi đã sử dụng 1 bài phép 6+ tiêu hao trong trận đấu.",
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_vanguard_sergeant", name = "Trung Sĩ Tiên Phong", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 3, basePower = 3, baseHealth = 3, keywords = emptySet(),
            description = "Khi ta được triệu hồi, tạo trên tay 1 lá Vì Demacia!.",
            subtype = "ELITE", rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_lux_laurent_protege", name = "Môn Đệ Laurent", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 3, basePower = 2, baseHealth = 4, keywords = setOf(Keyword.CHALLENGER),
            description = "Thách Đấu.",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_succession", name = "Kế Thừa", region = Region.DEMACIA, type = CardType.SPELL,
            cost = 3, spellSpeed = SpellSpeed.SLOW,
            description = "Chậm. Triệu hồi 1 lá Tiên Phong Bất Khuất.",
            effectType = CardEffectType.SUMMON_DAUNTLESS_VANGUARD, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ALLY,
                targetCount = 0,
                scope = EffectScope.NONE
            ),
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_mageseeker_investigator", name = "Tầm Pháp Tưởng Khách", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 4, basePower = 4, baseHealth = 4, keywords = emptySet(),
            description = "Ban cho ta +2|+2 nếu ngươi đã sử dụng 1 bài phép 6+ tiêu hao trong trận đấu.",
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_remembrance", name = "Tưởng Niệm", region = Region.DEMACIA, type = CardType.SPELL,
            cost = 6, spellSpeed = SpellSpeed.SLOW,
            description = "Chậm. Ta được giảm 1 tiêu hao với mỗi đồng minh hy sinh trong vòng này. Triệu hồi một tùy tùng 5 tiêu hao ngẫu nhiên thuộc Demacia.",
            effectType = CardEffectType.REMEMBRANCE_SUMMON, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ALLY,
                targetCount = 0,
                scope = EffectScope.NONE
            ),
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_for_demacia", name = "Vì Demacia!", region = Region.DEMACIA, type = CardType.SPELL,
            cost = 6, spellSpeed = SpellSpeed.SLOW,
            description = "Chậm. Ban +3|+3 cho tất cả đồng minh trong vòng này.",
            effectType = CardEffectType.FOR_DEMACIA_BUFF, effectValue = 3,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ALLY,
                targetCount = 0,
                scope = EffectScope.ALL_ALLIES
            ),
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_redoubled_valor", name = "Trí Dũng Song Toàn", region = Region.DEMACIA, type = CardType.SPELL,
            cost = 6, spellSpeed = SpellSpeed.SLOW,
            description = "Chậm. Hồi đầy máu và nhân đôi Sức Mạnh, Máu cho 1 đồng minh.",
            effectType = CardEffectType.REDOUBLED_VALOR, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_dauntless_vanguard", name = "Tiên Phong Bất Khuất", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 3, basePower = 3, baseHealth = 3, keywords = emptySet(),
            description = "Tinh Nhuệ.",
            subtype = "ELITE", isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        // --- TÙY TÙNG 5 TIÊU HAO DEMACIA (TƯỞNG NIỆM) ---
        CardTemplate(
            id = "card_linh_moi_tot_bung", name = "Lính Mới Tốt Bụng", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 5, basePower = 5, baseHealth = 5, keywords = emptySet(),
            description = "Khi ta được triệu hồi, trao Lá Chắn cho các đồng minh Đã Trang Bị trong vòng này.",
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_rong_dat", name = "Rồng Đất", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 5, basePower = 0, baseHealth = 6, keywords = setOf(Keyword.FURY, Keyword.FORMIDABLE),
            description = "Cuồng Nộ, Dũng Mãnh. Cuồng Nộ ban +0|+2 cho ta thay vì +1|+1.",
            isDragon = true, isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_rong_thinh_no", name = "Rồng Thịnh Nộ", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 5, basePower = 4, baseHealth = 5, keywords = setOf(Keyword.CHALLENGER, Keyword.FURY),
            description = "Thách Đấu, Cuồng Nộ.",
            isDragon = true, isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_sung_khung_dong_hanh", name = "Sừng Khủng Đồng Hành", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 5, basePower = 5, baseHealth = 6, keywords = setOf(Keyword.SCOUT),
            description = "Trinh Sát.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_tam_phap_ky_di", name = "Tầm Pháp Kỳ Dị", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 5, basePower = 2, baseHealth = 3, keywords = setOf(Keyword.CHALLENGER),
            description = "Thách Đấu. Khi ta được triệu hồi, ban Linh Hồn cho các đồng minh khác.",
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_tham_minh_ho_ve", name = "Thậm Minh Hộ Vệ", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 5, basePower = 5, baseHealth = 5, keywords = emptySet(),
            description = "Khi ta được triệu hồi, ban cho ta Hút Máu và Kiên Cường nếu có đồng minh hy sinh trong vòng này.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        // --- CÔNG CỤ TÔI LUYỆN, VŨ KHÍ TỰ CHẾ (IMPROVISE) & MẢNH RÈN LẠI (REFORGE) ---
        CardTemplate(
            id = "card_forged_instrument", name = "Công Cụ Tôi Luyện", region = Region.FRELJORD, type = CardType.EQUIPMENT,
            cost = 1, basePower = 1, baseHealth = 1, keywords = emptySet(),
            description = "Trang Bị. Tạo ra khi Tôi Luyện đồng minh chưa có Trang Bị.",
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_imp_scythe", name = "Săn Cá Lớn", region = Region.BILGEWATER, type = CardType.EQUIPMENT,
            cost = 2, basePower = 2, baseHealth = 0, keywords = setOf(Keyword.OVERWHELM),
            description = "Trang Bị Ứng Biến. +2|+0, Áp Đảo.",
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_imp_pot_lid", name = "Chảo Giày Vò", region = Region.DEMACIA, type = CardType.EQUIPMENT,
            cost = 2, basePower = 2, baseHealth = 0, keywords = setOf(Keyword.TOUGH),
            description = "Trang Bị Ứng Biến. +2|+0, Kiên Cường.",
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_imp_fishing_rod", name = "Cần Câu Chiến Đấu", region = Region.BILGEWATER, type = CardType.EQUIPMENT,
            cost = 2, basePower = 2, baseHealth = 1, keywords = emptySet(),
            description = "Trang Bị Ứng Biến. +2|+1. Tấn Công: Nhận 1 năng lượng bài phép.",
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_imp_hammer", name = "Công Cụ Sửa Chữa 5000", region = Region.FRELJORD, type = CardType.EQUIPMENT,
            cost = 2, basePower = 2, baseHealth = 0, keywords = setOf(Keyword.QUICK_ATTACK),
            description = "Trang Bị Ứng Biến. +2|+0, Đột Kích.",
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_imp_oar", name = "Đặc Quyền Kẻ Chăn Cừu", region = Region.BILGEWATER, type = CardType.EQUIPMENT,
            cost = 2, basePower = 3, baseHealth = 2, keywords = setOf(Keyword.CANT_BLOCK),
            description = "Trang Bị Ứng Biến. +3|+2, Không Thể Chặn Đòn.",
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_imp_trophy", name = "Nồi Giày Vò", region = Region.BILGEWATER, type = CardType.EQUIPMENT,
            cost = 2, basePower = 1, baseHealth = 2, keywords = setOf(Keyword.IMPACT), impactStacks = 1,
            description = "Trang Bị Ứng Biến. +1|+2, Khí Lực 1.",
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_imp_torch", name = "Búa Sa Mạc", region = Region.NOXUS, type = CardType.EQUIPMENT,
            cost = 2, basePower = 2, baseHealth = 0, keywords = setOf(Keyword.FEARSOME),
            description = "Trang Bị Ứng Biến. +2|+0, Đáng Sợ.",
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_imp_trident", name = "Bồ Cào Bảo Vật", region = Region.BILGEWATER, type = CardType.EQUIPMENT,
            cost = 2, basePower = 1, baseHealth = 0, keywords = setOf(Keyword.SCOUT),
            description = "Trang Bị Ứng Biến. +1|+0, Trinh Sát.",
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_reforge_frag_1", name = "Mảnh Gươm Nhanh", region = Region.NOXUS, type = CardType.SPELL,
            cost = 1, spellSpeed = SpellSpeed.FOCUS, keywords = setOf(Keyword.QUICK_ATTACK),
            description = "Tập Trung. Ban Tấn Công Nhanh cho 1 đồng minh trong vòng này. Dùng đủ 3 Mảnh Kiếm sẽ tạo Lưỡi Kiếm Lưu Đày.",
            effectType = CardEffectType.BUFF_ALLY_STATS, effectValue = 0,
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_reforge_frag_2", name = "Mảnh Gươm Áp Đảo", region = Region.NOXUS, type = CardType.SPELL,
            cost = 1, spellSpeed = SpellSpeed.FOCUS, keywords = setOf(Keyword.OVERWHELM),
            description = "Tập Trung. Ban Áp Đảo cho 1 đồng minh trong vòng này. Dùng đủ 3 Mảnh Kiếm sẽ tạo Lưỡi Kiếm Lưu Đày.",
            effectType = CardEffectType.BUFF_ALLY_STATS, effectValue = 0,
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_reforge_frag_3", name = "Mảnh Gươm Sắc Bén", region = Region.NOXUS, type = CardType.SPELL,
            cost = 1, spellSpeed = SpellSpeed.FOCUS, keywords = emptySet(),
            description = "Tập Trung. Ban +2|+0 cho 1 đồng minh trong vòng này. Dùng đủ 3 Mảnh Kiếm sẽ tạo Lưỡi Kiếm Lưu Đày.",
            effectType = CardEffectType.BUFF_ALLY_STATS, effectValue = 2,
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_blade_of_the_exile", name = "Lưỡi Kiếm Lưu Đày", region = Region.NOXUS, type = CardType.SPELL,
            cost = 1, spellSpeed = SpellSpeed.SLOW, keywords = setOf(Keyword.QUICK_ATTACK, Keyword.OVERWHELM),
            description = "Chậm. Ban +2|+0, Tấn Công Nhanh và Áp Đảo cho 1 đồng minh.",
            effectType = CardEffectType.BUFF_ALLY_STATS, effectValue = 2,
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET),
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        // --- BỘ BÀI LISSANDRA (BƯỚC 1) ---
        CardTemplate(
            id = "card_dong_bang_sieu_toc", name = "Đóng Băng Siêu Tốc", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 3, spellSpeed = SpellSpeed.BURST, keywords = setOf(Keyword.ELEMENTAL),
            description = "Siêu Tốc, Nguyên Tố. Đóng Băng 1 kẻ địch.",
            effectType = CardEffectType.FROSTBITE_TARGET, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_troll_an_xac", name = "Troll Ăn Xác", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 2, basePower = 0, baseHealth = 4, keywords = emptySet(),
            description = "Khi ta được triệu hồi, ban cho ta +3|+0 nếu ngươi Chứng Kiến 1 lá bài 8+ tiêu hao.",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_co_dien", name = "Cổ Diện", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 2, basePower = 0, baseHealth = 3, keywords = emptySet(),
            description = "Bắt Đầu Vòng Đấu: Nhận thêm 1 ngọc năng lượng trong vòng này nếu ngươi Chứng Kiến 1 lá bài 8+ tiêu hao.",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_dau_hang_truoc_gia_lanh", name = "Đầu Hàng Trước Giá Lạnh", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 4, spellSpeed = SpellSpeed.BURST, keywords = setOf(Keyword.ELEMENTAL),
            description = "Siêu Tốc, Nguyên Tố. Đóng Băng 1 kẻ địch. Triệu hồi 1 lá Tùy Tùng Đóng Băng.",
            effectType = CardEffectType.SUCCUMB_TO_THE_COLD, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_chon_vui_duoi_bang", name = "Chôn Vùi Dưới Băng", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 9, spellSpeed = SpellSpeed.SLOW, keywords = setOf(Keyword.ELEMENTAL),
            description = "Chậm, Nguyên Tố. Hủy Diệt từng kẻ địch để triệu hồi vào vị trí đó 1 lá Hàn Băng Mộ với kẻ địch được lưu giữ bên trong.",
            effectType = CardEffectType.BURIED_IN_ICE, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.NONE,
                targetCount = 0,
                scope = EffectScope.ALL_ENEMIES
            ),
            rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_con_thinh_no_cua_freljord", name = "Cơn Thịnh Nộ Của Freljord", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 8, basePower = 8, baseHealth = 8, keywords = setOf(Keyword.OVERWHELM),
            description = "Áp Đảo. Xuất Trận: Đóng Băng 1 kẻ địch. Kẻ địch có 3- Sức Mạnh không thể chặn đòn.",
            effectType = CardEffectType.FROSTBITE_TARGET, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                allowFewerTargets = true,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_loi_khan_cau_sam_set", name = "Lời Khấn Cầu Sấm Sét", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 3, spellSpeed = SpellSpeed.SLOW, keywords = setOf(Keyword.ELEMENTAL),
            description = "Chậm, Nguyên Tố. Rút 1 lá bài. Triệu hồi 1 lá Biểu Tượng Bão Tố.",
            effectType = CardEffectType.INVOCATION_OF_THUNDER, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ALLY,
                targetCount = 0,
                scope = EffectScope.NONE
            ),
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_boadir_hac_bang", name = "Boadir Hắc Băng", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 8, basePower = 8, baseHealth = 8, keywords = emptySet(),
            description = "Rồng. Khi ta được triệu hồi, triệu hồi 2 lá Tùy Tùng Đóng Băng và đẩy nhanh đếm ngược của chúng về 2.",
            isDragon = true, subtype = "DRAGON", rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_yeti_vuc_tham", name = "Yeti Vực Thẳm", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 3, basePower = 3, baseHealth = 3, keywords = emptySet(),
            description = "Yeti. Xuất Trận: Đóng Băng một kẻ địch. Nếu kẻ địch đó có ít Máu hơn ta, ban cho kẻ địch đó Kích Động trong vòng này.",
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                allowFewerTargets = true,
                scope = EffectScope.SINGLE_TARGET
            ),
            subtype = "YETI", rarity = Rarity.COMMON
        ),
        // --- LISSANDRA & CÁC LÁ BÀI LIÊN QUAN (BƯỚC 2) ---
        CardTemplate(
            id = "card_lissandra", name = "Lissandra", region = Region.FRELJORD, type = CardType.CHAMPION,
            cost = 3, basePower = 2, baseHealth = 3, keywords = setOf(Keyword.TOUGH),
            isChampion = true,
            levelUpRequirementText = "Ngươi đã triệu hồi 2+ đồng minh có 8+ tiêu hao. Khi ta thăng cấp, tạo trên tay 1 lá Thần Vệ Diệt Vong.",
            description = "Kiên Cường. Khi ta được triệu hồi, triệu hồi 1 lá Tùy Tùng Đóng Băng và đẩy nhanh lá bài đó lên 2 vòng. (Lv2: Nhà Chính nhận Kiên Cường. Bắt Đầu Vòng Đấu: Tạo trên tay 1 lá Mảnh Băng Phù Du 0 tiêu hao.)",
            levelUpPowerBonus = 1, levelUpHealthBonus = 1, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_tuy_tung_dong_bang", name = "Tùy Tùng Đóng Băng", region = Region.FRELJORD, type = CardType.LANDMARK,
            cost = 1, keywords = emptySet(),
            countdownRounds = 9,
            description = "Địa Danh. Đếm Ngược Từ 9: Triệu hồi 1 lá Băng Vệ Tùy Tùng.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_bang_ve_tuy_tung", name = "Băng Vệ Tùy Tùng", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 8, basePower = 8, baseHealth = 8, keywords = setOf(Keyword.OVERWHELM),
            description = "Áp Đảo.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_than_ve_diet_vong", name = "Thần Vệ Diệt Vong", region = Region.FRELJORD, type = CardType.UNIT,
            cost = 17, basePower = 11, baseHealth = 17, keywords = emptySet(),
            description = "Ta có 0 tiêu hao nếu ngươi đã triệu hồi 5+ đồng minh có 8+ tiêu hao trong trận đấu này. Tấn Công: Hủy Diệt bộ bài của đối thủ, để lại 3 lá bài không phải anh hùng.",
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_lissandra_entomb", name = "Hầm Mộ", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 5, spellSpeed = SpellSpeed.FAST, keywords = setOf(Keyword.ELEMENTAL),
            description = "Nhanh, Nguyên Tố. Hủy Diệt 1 bài quân để triệu hồi vào vị trí đó 1 lá Hàn Băng Mộ với bài quân được lưu giữ bên trong.",
            effectType = CardEffectType.ENTOMB_UNIT, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ANY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_han_bang_mo", name = "Hàn Băng Mộ", region = Region.FRELJORD, type = CardType.LANDMARK,
            cost = 1, keywords = emptySet(),
            countdownRounds = 2,
            description = "Địa Danh. Đếm Ngược Từ 2: Thả bài quân bị giam giữ bên trong ra sân. Nếu Hàn Băng Mộ bị phá hủy trước khi hết Đếm Ngược, bài quân bên trong sẽ mất vĩnh viễn.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_manh_bang", name = "Mảnh Băng", region = Region.FRELJORD, type = CardType.SPELL,
            cost = 3, spellSpeed = SpellSpeed.FAST, keywords = setOf(Keyword.ELEMENTAL),
            description = "Nhanh, Nguyên Tố. Gây 1 sát thương lên TẤT CẢ ĐỐI TƯỢNG.",
            effectType = CardEffectType.ICE_SHARD_DAMAGE, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.NONE,
                targetCount = 0,
                scope = EffectScope.ALL_UNITS
            ),
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_bieu_tuong_bao_to", name = "Biểu Tượng Bão Tố", region = Region.FRELJORD, type = CardType.LANDMARK,
            cost = 1, keywords = emptySet(),
            countdownRounds = 0,
            description = "Biểu Tượng Bão Tố có thể cộng dồn. Các đồng minh Khổng Lồ được giảm 1 tiêu hao. Hủy diệt ta khi ngươi sử dụng 1 đồng minh Khổng Lồ.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        // --- VLADIMIR & BỘ BÀI ---
        CardTemplate(
            id = "card_vladimir", name = "Vladimir", region = Region.NOXUS, type = CardType.CHAMPION,
            cost = 5, basePower = 5, baseHealth = 5, keywords = setOf(Keyword.FEARSOME),
            isChampion = true,
            levelUpRequirementText = "5+ đồng minh đã nhận sát thương và sống sót.",
            description = "Đáng Sợ. Xuất Trận (Kỹ Năng): Gây 1 sát thương lên số lượng đồng minh bất kỳ để gây cùng lượng sát thương đó lên 1 kẻ địch.\nThăng cấp (+1|+1, Hồi Phục): Tấn Công (Kỹ Năng) — Với mỗi đồng minh đang tấn công ở bên phải ta, gây 1 sát thương lên đồng minh đó và Hấp Thụ 1 máu từ Nhà Chính của đối thủ.",
            effectType = CardEffectType.VLADIMIR_CRIMSON_PACT, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT_PAIR,
                targetSide = TargetSide.ALLY_AND_ENEMY,
                targetCount = 2,
                allowFewerTargets = true,
                scope = EffectScope.MULTI_TARGET
            ),
            levelUpPowerBonus = 1, levelUpHealthBonus = 1,
            isCollectibleReward = false, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "skill_vladimir_play", name = "Hiệp Ước Đỏ Thẫm", region = Region.NOXUS, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.SKILL,
            description = "Kỹ Năng: Gây 1 sát thương lên số lượng đồng minh bất kỳ để gây cùng lượng sát thương đó lên 1 kẻ địch.",
            effectType = CardEffectType.VLADIMIR_CRIMSON_PACT, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT_PAIR,
                targetSide = TargetSide.ALLY_AND_ENEMY,
                targetCount = 2,
                allowFewerTargets = true,
                scope = EffectScope.MULTI_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "skill_vladimir_attack", name = "Huyết Trào Đỏ Thẫm", region = Region.NOXUS, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.SKILL,
            description = "Kỹ Năng: Với mỗi đồng minh đang tấn công ở bên phải Vladimir, gây 1 sát thương lên đồng minh đó và Hấp Thụ 1 máu từ Nhà Chính của đối thủ.",
            effectType = CardEffectType.VLADIMIR_ATTACK_SKILL, effectValue = 1,
            targeting = CardTargetingSpec(scope = EffectScope.MULTI_TARGET),
            isCollectibleReward = false, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_huyet_hau", name = "Huyết Hầu", region = Region.NOXUS, type = CardType.UNIT,
            cost = 2, basePower = 2, baseHealth = 2, keywords = emptySet(),
            description = "Xuất Trận: Gây 1 sát thương lên 1 đồng minh, đồng thời ban +1|+0 và Áp Đảo cho đồng minh đó.",
            effectType = CardEffectType.HUYET_HAU_PLAY, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                allowFewerTargets = true,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = true, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_nhen_cung", name = "Nhện Cưng", region = Region.NOXUS, type = CardType.UNIT,
            cost = 1, basePower = 2, baseHealth = 1, keywords = setOf(Keyword.FEARSOME),
            description = "Đáng Sợ.",
            subtype = "SPIDER",
            isCollectibleReward = true, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_huyet_do", name = "Huyết Đồ", region = Region.NOXUS, type = CardType.UNIT,
            cost = 2, basePower = 2, baseHealth = 3, keywords = emptySet(),
            description = "Nếu ta nhận sát thương và sống sót, gây 1 sát thương lên Nhà Chính của đối thủ.",
            isCollectibleReward = true, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_huyet_minh", name = "Huyết Minh", region = Region.NOXUS, type = CardType.UNIT,
            cost = 4, basePower = 5, baseHealth = 5, keywords = emptySet(),
            description = "Khi ta được triệu hồi, gây 1 sát thương lên tất cả đồng minh khác.",
            isCollectibleReward = true, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_huyet_giam", name = "Huyết Giám", region = Region.NOXUS, type = CardType.UNIT,
            cost = 3, basePower = 3, baseHealth = 3, keywords = emptySet(),
            description = "Nếu ta nhận sát thương và sống sót, tạo trên tay 1 Huyết bài ngẫu nhiên.",
            isCollectibleReward = true, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_no_mau_tra_mau", name = "Nợ Máu Trả Máu", region = Region.NOXUS, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.BURST,
            description = "Gây 1 sát thương lên 1 tùy tùng đồng minh. Nếu tùy tùng đó sống sót, tạo trên tay 1 bản sao của tùy tùng đó.",
            effectType = CardEffectType.NO_MAU_TRA_MAU, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = true, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_ke_du_cuoc_vui", name = "Kẻ Dự Cuộc Vui", region = Region.NOXUS, type = CardType.SPELL,
            cost = 3, spellSpeed = SpellSpeed.FOCUS,
            description = "Gây 2 sát thương lên 1 đồng minh và trao +2|+0 cho các đồng minh khác trong vòng này.",
            effectType = CardEffectType.KE_DU_CUOC_VUI, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = true, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_quan_doan_thiet_giap", name = "Quân Đoàn Thiết Giáp", region = Region.NOXUS, type = CardType.UNIT,
            cost = 3, basePower = 5, baseHealth = 1, keywords = emptySet(),
            description = "Xuất Trận: Gây 3 sát thương lên 1 đồng minh và gây 3 sát thương lên 1 kẻ địch.",
            effectType = CardEffectType.QUAN_DOAN_THIET_GIAP_SKILL, effectValue = 3,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT_PAIR,
                targetSide = TargetSide.ALLY_AND_ENEMY,
                targetCount = 2,
                allowFewerTargets = true,
                scope = EffectScope.MULTI_TARGET
            ),
            isCollectibleReward = true, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "skill_quan_doan_thiet_giap", name = "Pháo Kích Thiết Giáp", region = Region.NOXUS, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.SKILL,
            description = "Kỹ Năng: Gây 3 sát thương lên 1 đồng minh và gây 3 sát thương lên 1 kẻ địch.",
            effectType = CardEffectType.QUAN_DOAN_THIET_GIAP_SKILL, effectValue = 3,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT_PAIR,
                targetSide = TargetSide.ALLY_AND_ENEMY,
                targetCount = 2,
                allowFewerTargets = true,
                scope = EffectScope.MULTI_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_huyet_thuat", name = "Huyết Thuật", region = Region.NOXUS, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.FAST,
            description = "Xuất Trận lá Thủy Triều Máu, Hồ Máu hoặc Thương Vụ Huyết Sắc.",
            effectType = CardEffectType.HUYET_THUAT_CHOICE, effectValue = 0,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.NONE,
                scope = EffectScope.NONE
            ),
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_thuong_vu_huyet_sac", name = "Thương Vụ Huyết Sắc", region = Region.NOXUS, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.FAST,
            description = "Gây 10 sát thương bài phép lên Nhà Chính của ngươi. Rút 1 lá và giảm 4 tiêu hao của nó trong vòng này.",
            effectType = CardEffectType.THUONG_VU_HUYET_SAC, effectValue = 10,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.NONE,
                scope = EffectScope.NONE
            ),
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_ho_mau", name = "Hồ Máu", region = Region.NOXUS, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.FAST,
            description = "Gây 5 sát thương bài phép lên Nhà Chính của ngươi. Ban Khiên Phép cho một đồng minh trong vòng đấu này và đưa đồng minh đó ra khỏi giao tranh.",
            effectType = CardEffectType.HO_MAU, effectValue = 5,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                allowFewerTargets = false,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_thuy_trieu_mau", name = "Thủy Triều Máu", region = Region.NOXUS, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.FAST,
            description = "Chọn các đồng minh và gây 1 sát thương bài phép lên mỗi đồng minh đó, rồi gây tổng sát thương lên 1 đối tượng bất kỳ và Nhà Chính của ngươi.",
            effectType = CardEffectType.THUY_TRIEU_MAU, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT_OR_NEXUS,
                targetSide = TargetSide.ANY,
                targetCount = 1,
                allowFewerTargets = true,
                scope = EffectScope.MULTI_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_vladimir_truyen_mau", name = "Vladimir Truyền Máu", region = Region.NOXUS, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.BURST,
            description = "Siêu Tốc. Gây 1 sát thương lên 1 đồng minh và trao +2|+2 cho 1 đồng minh khác trong vòng này. Tạo 1 lá Vladimir trong bộ bài.",
            effectType = CardEffectType.VLADIMIR_CHAMPION_SPELL, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 2,
                allowFewerTargets = false,
                scope = EffectScope.MULTI_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_living_shadow", name = "Phân Thân Bóng Tối", region = Region.IONIA, type = CardType.UNIT,
            cost = 3, basePower = 3, baseHealth = 2, keywords = setOf(Keyword.EPHEMERAL),
            description = "Cảm Tử.",
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_zed_ao_anh_bong_dem", name = "Zed Ảo Ảnh Bóng Đêm", region = Region.IONIA, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.FAST,
            description = "Thu Về 1 đồng minh để triệu hồi vào vị trí đó 1 lá Phân Thân Bóng Tối. Tạo 1 lá Zed trong bộ bài.",
            effectType = CardEffectType.ZED_SHADOWSHIFT, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                allowFewerTargets = false,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_qua_khu_den_toi", name = "Quá Khứ Đen Tối", region = Region.IONIA, type = CardType.SPELL,
            cost = 5, spellSpeed = SpellSpeed.FAST,
            description = "Thu Về mỗi đồng minh và triệu hồi vào vị trí đó 1 lá Phân Thân Bóng Tối.",
            effectType = CardEffectType.ZED_QUA_KHU_DEN_TOI, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.NONE,
                targetCount = 0,
                scope = EffectScope.ALL_ALLIES
            ),
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_dau_an_tu_than", name = "Dấu Ấn Tử Thần", region = Region.IONIA, type = CardType.SPELL,
            cost = 3, spellSpeed = SpellSpeed.FAST,
            description = "Xóa bỏ Cảm Tử khỏi 1 đồng minh và chuyển sang cho 1 kẻ địch.",
            effectType = CardEffectType.DEATH_MARK_TRANSFER, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT_PAIR,
                targetSide = TargetSide.ALLY_AND_ENEMY,
                targetCount = 2,
                allowFewerTargets = false,
                scope = EffectScope.MULTI_TARGET
            ),
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_ren_hac_dao", name = "Ren Hắc Đao", region = Region.IONIA, type = CardType.UNIT,
            cost = 4, basePower = 4, baseHealth = 3, keywords = setOf(Keyword.QUICK_ATTACK),
            description = "Ra Đòn: Tạo trên tay 1 lá Quỷ Dữ Bóng Tối.",
            rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_quy_du_bong_toi", name = "Quỷ Dữ Bóng Tối", region = Region.IONIA, type = CardType.UNIT,
            cost = 1, basePower = 4, baseHealth = 3, keywords = setOf(Keyword.EPHEMERAL),
            description = "Cảm Tử.",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_ao_ma", name = "Ảo Ma", region = Region.IONIA, type = CardType.SPELL,
            cost = 1, spellSpeed = SpellSpeed.BURST,
            description = "Trao Huyền Ảo cho 1 đồng minh trong vòng này.",
            effectType = CardEffectType.GHOST_ELUSIVE, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                allowFewerTargets = false,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_binh_minh_va_hoang_hon", name = "Bình Minh Và Hoàng Hôn", region = Region.IONIA, type = CardType.SPELL,
            cost = 6, spellSpeed = SpellSpeed.SLOW,
            description = "Triệu hồi 2 bản sao y hệt của 1 đồng minh. Bản sao có Cảm Tử.",
            effectType = CardEffectType.DAWN_AND_DUSK, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                allowFewerTargets = false,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_linh_canh_greenglade", name = "Lính Canh Greenglade", region = Region.IONIA, type = CardType.UNIT,
            cost = 2, basePower = 2, baseHealth = 2, keywords = emptySet(),
            description = "Yordle. Ra Đòn: Giảm 1 tiêu hao của bài quân có tiêu hao cao nhất trên tay.",
            subtype = "YORDLE", rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_nghe_nhan", name = "Nghệ Nhân", region = Region.IONIA, type = CardType.UNIT,
            cost = 3, basePower = 3, baseHealth = 2, keywords = emptySet(),
            description = "Triệu Hồi: Chọn 1 kẻ địch có Sức Mạnh thấp hơn ta và Thu Về tay địch.",
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                allowFewerTargets = true,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_dau_hieu_xuan_sang", name = "Dấu Hiệu Xuân Sang", region = Region.IONIA, type = CardType.UNIT,
            cost = 2, basePower = 2, baseHealth = 2, keywords = setOf(Keyword.SUPPORT),
            supportKeyword = Keyword.LIFESTEAL,
            description = "Hỗ Trợ: Ban Hút Máu cho đồng minh được ta hỗ trợ trong vòng này.",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_hau_dai_vien", name = "Hậu Đài Viên", region = Region.IONIA, type = CardType.UNIT,
            cost = 2, basePower = 4, baseHealth = 2, keywords = setOf(Keyword.EPHEMERAL),
            description = "Cảm Tử. Xuất Trận: Làm Choáng 1 kẻ địch.",
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                allowFewerTargets = true,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "skill_hau_dai_vien", name = "Hậu Đài Viên", region = Region.IONIA, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.SKILL,
            description = "Kỹ Năng. Làm Choáng 1 kẻ địch.",
            effectType = CardEffectType.STUN_TARGET, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                allowFewerTargets = true,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_xin_zhao", name = "Xin Zhao", region = Region.DEMACIA, type = CardType.CHAMPION,
            cost = 4, basePower = 4, baseHealth = 5, keywords = setOf(Keyword.CHALLENGER),
            description = "Thách Đấu. Thăng Cấp: Thách đấu 3 kẻ địch. Lv2: Áp Đảo, Thách Đấu, Đột Kích. Mỗi khi ta thách đấu, nhận +1|+1 trong vòng này. Nếu tiêu diệt được địch, nhận +1|+1 vĩnh viễn.",
            isChampion = true,
            levelUpRequirementText = "Thách đấu 3 kẻ địch.",
            levelUpPowerBonus = 2, levelUpHealthBonus = 1,
            subtype = "ELITE", secondaryRegion = Region.IONIA,
            isCollectibleReward = false, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_xin_zhao_spell_1", name = "Liên Hoàn Tam Kích I", region = Region.DEMACIA, type = CardType.SPELL,
            cost = 3, spellSpeed = SpellSpeed.SLOW,
            description = "Chậm. Gây 1 sát thương lên 1 kẻ địch. Tạo lá Liên Hoàn Tam Kích II (0 tiêu hao) trên tay và tráo 1 Xin Zhao vào bộ bài.",
            effectType = CardEffectType.XIN_ZHAO_SPELL_STAGE_1, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                allowFewerTargets = false,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_xin_zhao_spell_2", name = "Liên Hoàn Tam Kích II", region = Region.DEMACIA, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.FAST,
            description = "Nhanh. Gây 2 sát thương lên 1 kẻ địch. Tạo lá Liên Hoàn Tam Kích III (0 tiêu hao) trên tay.",
            effectType = CardEffectType.XIN_ZHAO_SPELL_STAGE_2, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                allowFewerTargets = false,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_xin_zhao_spell_3", name = "Liên Hoàn Tam Kích III", region = Region.DEMACIA, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.BURST,
            description = "Siêu Tốc. Làm Choáng 1 kẻ địch.",
            effectType = CardEffectType.XIN_ZHAO_SPELL_STAGE_3, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                allowFewerTargets = false,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_truong_thuong_dung_cam", name = "Trường Thương Dũng Cảm", region = Region.DEMACIA, type = CardType.EQUIPMENT,
            cost = 0, basePower = 1, baseHealth = 2, keywords = setOf(Keyword.CHALLENGER),
            description = "Trang Bị (duy nhất 1 lá cả trận). Ban +1|+2 và Thách Đấu. Khi người mang ta giết được địch, nhận +2 Máu tối đa. Khi người mang ta chết, trang bị trở về tay.",
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "skill_xin_zhao_4star", name = "Thương Thế Phá Trận", region = Region.DEMACIA, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.SKILL,
            description = "Kỹ Năng. Gây 3 sát thương lên kẻ địch bị Xin Zhao thách đấu và 2 sát thương lên 1 kẻ địch ngẫu nhiên.",
            effectType = CardEffectType.XIN_ZHAO_SKILL_4STAR, effectValue = 3,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.ENEMY,
                targetCount = 0,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_xin_laurent_bladekeeper", name = "Người Giữ Gươm Laurent", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 4, basePower = 3, baseHealth = 3, keywords = emptySet(),
            description = "Xuất Trận: Ban +2|+2 cho 1 đồng minh.",
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                allowFewerTargets = true,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_cithria_can_truong", name = "Cithria Can Trường", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 6, basePower = 6, baseHealth = 6, keywords = emptySet(),
            description = "Tấn Công: Trao +1|+1 và Đáng Sợ cho tất cả đồng minh đang tấn công khác trong vòng này.",
            subtype = "ELITE",
            rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_su_phu_nhiet_huyet", name = "Sư Phụ Nhiệt Huyết", region = Region.IONIA, type = CardType.UNIT,
            cost = 1, basePower = 2, baseHealth = 1, keywords = emptySet(),
            description = "Xuất Trận: Ban +1|+0 cho 1 đồng minh trên tay.",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_tu_choi", name = "Từ Chối", region = Region.IONIA, type = CardType.SPELL,
            cost = 4, spellSpeed = SpellSpeed.FAST,
            description = "Ngăn chặn 1 bài phép Nhanh, bài phép Chậm hoặc Kỹ Năng.",
            effectType = CardEffectType.DENY_SPELL_OR_SKILL,
            targeting = CardTargetingSpec(
                targetType = TargetType.SPELL_STACK,
                targetSide = TargetSide.ANY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_pix", name = "Pix!", region = Region.IONIA, type = CardType.UNIT,
            cost = 1, basePower = 0, baseHealth = 2, keywords = setOf(Keyword.BARRIER, Keyword.SUPPORT),
            description = "Lá Chắn. Hỗ Trợ: Trao +2|+1 cho đồng minh được ta hỗ trợ trong vòng này.",
            supportPowerBonus = 2, supportHealthBonus = 1,
            subtype = "FAE",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_lanh_chua_dang_kinh", name = "Lãnh Chúa Đáng Kính", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 2, basePower = 3, baseHealth = 2, keywords = emptySet(),
            description = "Lần đầu tiên ta Thách Đấu 1 kẻ địch, trao cho ta Lá Chắn trong vòng này.",
            subtype = "ELITE",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_huou_khang_ma_thach", name = "Hươu Kháng Ma Thạch", region = Region.DEMACIA, type = CardType.UNIT,
            cost = 4, basePower = 3, baseHealth = 5, keywords = setOf(Keyword.SUPPORT),
            description = "Hỗ Trợ: Ta nhận toàn bộ sát thương cho đồng minh được ta hỗ trợ trong vòng này.",
            rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_hay_vung_vang", name = "Hãy Vững Vàng!", region = Region.DEMACIA, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.BURST,
            description = "Trao +2|+2 cho 1 đồng minh trong vòng này.",
            effectType = CardEffectType.GIVE_ALLY_ROUND_STATS, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_reksai", name = "Rek'Sai", region = Region.SHURIMA, type = CardType.CHAMPION,
            cost = 3, basePower = 3, baseHealth = 6, keywords = setOf(Keyword.LURK),
            description = "Rình Rập. Khi ta Rình Rập hoặc Tấn Công: Ban +1|+0 cho tất cả đồng minh Kẻ Rình Rập Ở Mọi Nơi. Kết Thúc Vòng Đấu: Đặt ta vào bộ bài. Thăng Cấp: Ta đã tấn công với 10+ Sức Mạnh. Lv2 (4|7, Áp Đảo, Rình Rập): Khi ta thăng cấp, tạo trên tay 3 lá bài Kẻ Rình Rập. Khi ta Rình Rập hoặc Tấn Công: Ban +1|+0 cho tất cả đồng minh Kẻ Rình Rập Ở Mọi Nơi.",
            isChampion = true,
            levelUpRequirementText = "Ta đã tấn công với 10+ Sức Mạnh.",
            levelUpPowerBonus = 1, levelUpHealthBonus = 1,
            subtype = "LURKER",
            isCollectibleReward = false, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_ban_nang_tien_doan", name = "Bản Năng Tiên Đoán", region = Region.SHURIMA, type = CardType.SPELL,
            cost = 0, spellSpeed = SpellSpeed.BURST, keywords = emptySet(),
            description = "Siêu Tốc. Tiên Đoán.",
            effectType = CardEffectType.PREDICT_ONLY, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.NONE,
                targetCount = 0,
                scope = EffectScope.NONE
            ),
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_reksai_goi_bay", name = "Rek'Sai Gọi Bầy", region = Region.SHURIMA, type = CardType.SPELL,
            cost = 2, spellSpeed = SpellSpeed.BURST, keywords = setOf(Keyword.LURK),
            description = "Siêu Tốc, Rình Rập. Để Xuất Trận, đặt 1 lá bài từ trên tay lên trên cùng bộ bài. Tạo trên tay 2 lá Kẻ Rình Rập ngẫu nhiên. Tạo 1 lá Rek'Sai trong bộ bài.",
            effectType = CardEffectType.REKSAI_CHAMPION_SPELL, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.NONE,
                targetCount = 0,
                scope = EffectScope.NONE
            ),
            isCollectibleReward = false, rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_toc_hanh_hu_khong", name = "Tốc Hành Hư Không", region = Region.SHURIMA, type = CardType.SPELL,
            cost = 4, spellSpeed = SpellSpeed.FAST, keywords = setOf(Keyword.FLEETING),
            description = "Nhanh, Phù Du. Triệu hồi Rek'Sai từ bộ bài hoặc trên tay (nếu Rek'Sai đã ở trên sân, đưa cô ta về hàng dự bị nếu đang tấn công hoặc phòng thủ). Rek'Sai gây sát thương bằng Sức Mạnh của mình lên 1 kẻ địch.",
            effectType = CardEffectType.TOC_HANH_HU_KHONG, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                allowFewerTargets = false,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_xersai_moi_no", name = "Xer'sai Mới Nở", region = Region.SHURIMA, type = CardType.UNIT,
            cost = 1, basePower = 1, baseHealth = 1, keywords = setOf(Keyword.FEARSOME, Keyword.LURK),
            description = "Đe Dọa, Rình Rập.",
            subtype = "LURKER",
            isCollectibleReward = true, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_kiet_suc", name = "Kiệt Sức", region = Region.SHURIMA, type = CardType.SPELL,
            cost = 1, spellSpeed = SpellSpeed.BURST, keywords = emptySet(),
            description = "Siêu Tốc. Trao -2|-0 và Kích Động cho 1 kẻ địch trong vòng này.",
            effectType = CardEffectType.KIET_SUC, effectValue = 2,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                allowFewerTargets = false,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = true, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_xersai_bao_hieu", name = "Xer'sai Báo Hiệu", region = Region.SHURIMA, type = CardType.UNIT,
            cost = 3, basePower = 2, baseHealth = 3, keywords = setOf(Keyword.LURK),
            description = "Rình Rập. Xuất Trận: Tiên Đoán.",
            subtype = "LURKER",
            isCollectibleReward = true, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_cat_lun", name = "Cát Lún", region = Region.SHURIMA, type = CardType.SPELL,
            cost = 3, spellSpeed = SpellSpeed.BURST, keywords = setOf(Keyword.ELEMENTAL),
            description = "Siêu Tốc, Nguyên Tố. Trao -4|-0 cho 1 kẻ địch hoặc -1|-0 cho 2 kẻ địch trong vòng này. Vô hiệu hóa các đặc điểm có lợi của chúng trong vòng này.",
            effectType = CardEffectType.CAT_LUN, effectValue = 4,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 2,
                allowFewerTargets = true,
                scope = EffectScope.MULTI_TARGET
            ),
            isCollectibleReward = true, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_xerxareth", name = "Xerxa'reth, Kẻ Khổng Lồ Đáy Sâu", region = Region.SHURIMA, type = CardType.UNIT,
            cost = 5, basePower = 2, baseHealth = 6, keywords = setOf(Keyword.LURK),
            description = "Rình Rập. Tấn Công: Nếu ta có 8+ Sức Mạnh, trao cho ta Đe Dọa, Áp Đảo và Khiên Phép trong vòng này.",
            subtype = "LURKER",
            isCollectibleReward = true, rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_mau_trong_nuoc", name = "Máu Trong Nước", region = Region.BILGEWATER, type = CardType.SPELL,
            cost = 5, spellSpeed = SpellSpeed.SLOW, keywords = setOf(Keyword.LURK),
            description = "Chậm, Rình Rập. Gây 1 sát thương lên 1 đối tượng bất kỳ, sau đó Tiến Công.",
            effectType = CardEffectType.MAU_TRONG_NUOC, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT_OR_NEXUS,
                targetSide = TargetSide.ANY,
                targetCount = 1,
                allowFewerTargets = false,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = true, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_xersai_pha_da", name = "Xer'sai Phá Đá", region = Region.SHURIMA, type = CardType.UNIT,
            cost = 6, basePower = 3, baseHealth = 5, keywords = setOf(Keyword.OVERWHELM, Keyword.LURK),
            description = "Áp Đảo, Rình Rập.",
            subtype = "LURKER",
            isCollectibleReward = true, rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_bay_dan_quai_sung", name = "Bầy Đàn Quái Sừng", region = Region.SHURIMA, type = CardType.UNIT,
            cost = 7, basePower = 6, baseHealth = 6, keywords = setOf(Keyword.FURY),
            description = "Cuồng Nộ. Xuất Trận: Trao -1|-0 và vô hiệu hóa các đặc điểm có lợi của 2 kẻ địch.",
            effectType = CardEffectType.BAY_DAN_QUAI_SUNG_PLAY, effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 2,
                allowFewerTargets = true,
                scope = EffectScope.MULTI_TARGET
            ),
            isDragon = true, subtype = "DRAGON",
            isCollectibleReward = true, rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_mordekaiser",
            name = "Mordekaiser",
            region = Region.SHADOW_ISLES,
            secondaryRegion = Region.NOXUS,
            type = CardType.CHAMPION,
            cost = 7,
            basePower = 5,
            baseHealth = 8,
            keywords = setOf(Keyword.CHALLENGER),
            description = "Thách Đấu. Xuất Trận: Hy sinh tối đa 2 đồng minh. Khi ngươi thủ tiêu 1 đồng minh khác, hồi sinh đồng minh đó. Lv2/Lv3: Tấn Công: Cho tới hết trận đấu, Hấp Thụ 1 máu từ Nhà Chính của đối thủ khi ngươi thủ tiêu 1 bài quân. Lv3 (6★ — 13 Linh Hồn): Ta không thể bị tiêu diệt & nhận +1|+0 mỗi kẻ địch tiêu diệt.",
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 2,
                allowFewerTargets = true,
                scope = EffectScope.MULTI_TARGET
            ),
            isChampion = true,
            levelUpRequirementText = "15+ đồng minh đã hy sinh. Đồng minh có 5+ Sức Mạnh tính gấp đôi.",
            levelUpPowerBonus = 1,
            levelUpHealthBonus = 1,
            isCollectibleReward = false,
            rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_giap_bat_diet",
            name = "Giáp Bất Diệt",
            region = Region.NOXUS,
            type = CardType.SPELL,
            cost = 3,
            spellSpeed = SpellSpeed.BURST,
            keywords = emptySet(),
            description = "Siêu Tốc. Ban Bất Diệt cho 1 đồng minh.",
            effectType = CardEffectType.GRANT_DEATHLESS_ALLY,
            effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                allowFewerTargets = false,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false,
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_vuong_quoc_tu_vong",
            name = "Vương Quốc Tử Vong",
            region = Region.NOXUS,
            type = CardType.SPELL,
            cost = 2,
            spellSpeed = SpellSpeed.FOCUS,
            keywords = emptySet(),
            description = "Tập Trung. Chọn 1 đồng minh và 1 kẻ địch để chúng ra đòn lẫn nhau. Nếu có bên tử trận, Hấp Thụ 1 máu từ Nhà Chính địch.",
            effectType = CardEffectType.MORDEKAISER_DEATH_REALM,
            effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT_PAIR,
                targetSide = TargetSide.ALLY_AND_ENEMY,
                targetCount = 2,
                allowFewerTargets = false,
                scope = EffectScope.MULTI_TARGET
            ),
            isCollectibleReward = false,
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_mordekaiser_vuong_quoc_tu_vong",
            name = "Vương Quốc Tử Vong Của Mordekaiser",
            region = Region.NOXUS,
            type = CardType.SPELL,
            cost = 2,
            spellSpeed = SpellSpeed.FOCUS,
            keywords = emptySet(),
            description = "Tập Trung. Chọn 1 đồng minh và 1 kẻ địch để chúng ra đòn lẫn nhau. Nếu có bên tử trận, Hấp Thụ 1 máu từ Nhà Chính địch. Tạo 1 lá Mordekaiser trong bộ bài.",
            effectType = CardEffectType.MORDEKAISER_DEATH_REALM,
            effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT_PAIR,
                targetSide = TargetSide.ALLY_AND_ENEMY,
                targetCount = 2,
                allowFewerTargets = false,
                scope = EffectScope.MULTI_TARGET
            ),
            isCollectibleReward = false,
            rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_ac_linh_xieng_xich",
            name = "Ác Linh Xiềng Xích",
            region = Region.SHADOW_ISLES,
            type = CardType.UNIT,
            cost = 1,
            basePower = 1,
            baseHealth = 1,
            keywords = emptySet(),
            description = "Trăng Trối: Trong lần tới ngươi hồi sinh 1 đồng minh, tạo trên tay 1 bản sao của ta.",
            isCollectibleReward = true,
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_quan_doan_boc_pha",
            name = "Quân Đoàn Bộc Phá",
            region = Region.NOXUS,
            type = CardType.UNIT,
            cost = 2,
            basePower = 3,
            baseHealth = 2,
            keywords = emptySet(),
            description = "Trăng Trối: Gây 1 sát thương lên Nhà Chính của đối thủ.",
            isCollectibleReward = true,
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_bua_tiec_ghe_tom",
            name = "Bữa Tiệc Ghê Tởm",
            region = Region.SHADOW_ISLES,
            type = CardType.SPELL,
            cost = 2,
            spellSpeed = SpellSpeed.FAST,
            keywords = emptySet(),
            description = "Nhanh. Hấp Thụ 1 máu từ 1 bài quân để triệu hồi 1 lá Nhện Con.",
            effectType = CardEffectType.VILE_FEAST,
            effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ANY,
                targetCount = 1,
                allowFewerTargets = false,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = true,
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_ac_quy_dam_kiem",
            name = "Ác Quỷ Đâm Kiếm",
            region = Region.NOXUS,
            type = CardType.UNIT,
            cost = 3,
            basePower = 2,
            baseHealth = 3,
            keywords = setOf(Keyword.DEATHLESS),
            description = "Bất Diệt. Khi 1 đồng minh được hồi sinh, ban Thách Đấu cho đồng minh đó.",
            isCollectibleReward = true,
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_tieng_goi_man_suong",
            name = "Tiếng Gọi Màn Sương",
            region = Region.SHADOW_ISLES,
            type = CardType.SPELL,
            cost = 3,
            spellSpeed = SpellSpeed.FAST,
            keywords = emptySet(),
            description = "Nhanh. Hồi sinh 1 đồng minh bất kỳ đã hy sinh trong vòng này.",
            effectType = CardEffectType.MISTS_CALL,
            effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.NONE,
                targetSide = TargetSide.NONE,
                targetCount = 0,
                scope = EffectScope.NONE
            ),
            isCollectibleReward = true,
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_ban_tay_chet_choc",
            name = "Bàn Tay Chết Chóc",
            region = Region.SHADOW_ISLES,
            type = CardType.SPELL,
            cost = 3,
            spellSpeed = SpellSpeed.FAST,
            keywords = emptySet(),
            description = "Nhanh. Hy sinh 1 đồng minh để gây 5 sát thương lên 1 bài quân.",
            effectType = CardEffectType.SACRIFICE_DAMAGE,
            effectValue = 5,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT_PAIR,
                targetSide = TargetSide.ALLY_AND_ENEMY,
                targetCount = 2,
                allowFewerTargets = false,
                scope = EffectScope.MULTI_TARGET
            ),
            isCollectibleReward = true,
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_bong_ma_co_ngu",
            name = "Bóng Ma Cổ Ngữ",
            region = Region.SHADOW_ISLES,
            type = CardType.UNIT,
            cost = 4,
            basePower = 3,
            baseHealth = 3,
            keywords = emptySet(),
            description = "Xuất Trận: Hy sinh 1 đồng minh và hồi sinh ngay đồng minh đó.",
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                allowFewerTargets = true,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = true,
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_chua_te_mallat",
            name = "Chúa Tể Mallat",
            region = Region.NOXUS,
            type = CardType.UNIT,
            cost = 4,
            basePower = 5,
            baseHealth = 2,
            keywords = setOf(Keyword.DEATHLESS),
            description = "Bất Diệt.",
            isCollectibleReward = true,
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_may_sao_chep",
            name = "Máy Sao Chép",
            region = Region.PILTOVER_ZAUN,
            type = CardType.SPELL,
            cost = 2,
            spellSpeed = SpellSpeed.SLOW,
            description = "Chọn 1 đồng minh. Triệu hồi 1 bản sao với chỉ số và hiệu ứng y hệt của đồng minh đó.",
            effectType = CardEffectType.EXACT_COPY_ALLY,
            effectValue = 1,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false,
            rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_baron_nashor",
            name = "Baron Nashor",
            region = Region.RUNETERRA,
            type = CardType.UNIT,
            cost = 9,
            basePower = 2,
            baseHealth = 200,
            keywords = emptySet(),
            description = "Ta không thể bị Câm Lặng, Thu Về hoặc bị tiêu diệt trừ khi bị sát thương.\nKết Thúc Vòng Đấu: Tất cả kẻ địch Ra Đòn lên ta và ta Ra Đòn lên chúng. Ban cho ta +2|+0.",
            isCollectibleReward = false,
            rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_champ_baron_nashor",
            name = "Baron Nashor",
            region = Region.RUNETERRA,
            type = CardType.CHAMPION,
            cost = 9,
            basePower = 2,
            baseHealth = 200,
            keywords = emptySet(),
            description = "Ta không thể bị Câm Lặng, Thu Về hoặc bị tiêu diệt trừ khi bị sát thương.\nKết Thúc Vòng Đấu: Tất cả kẻ địch Ra Đòn lên ta và ta Ra Đòn lên chúng. Ban cho ta +2|+0.",
            isChampion = true,
            levelUpRequirementText = "Tướng Hư Không (Không thăng cấp).",
            levelUpPowerBonus = 0,
            levelUpHealthBonus = 0,
            isCollectibleReward = false,
            rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_baron_phuc_han",
            name = "Baron Nashor: Phục Hận",
            region = Region.SHADOW_ISLES,
            type = CardType.SPELL,
            cost = 6,
            spellSpeed = SpellSpeed.FAST,
            description = "Nhanh. Tiêu diệt 1 bài quân. Tạo 1 lá Baron Nashor trong bộ bài.",
            effectType = CardEffectType.VENGEANCE_KILL,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ANY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false,
            rarity = Rarity.LEGENDARY
        ),
        CardTemplate(
            id = "card_phuc_han",
            name = "Phục Hận",
            region = Region.SHADOW_ISLES,
            type = CardType.SPELL,
            cost = 6,
            spellSpeed = SpellSpeed.FAST,
            description = "Tiêu diệt 1 bài quân.",
            effectType = CardEffectType.VENGEANCE_KILL,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ANY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_linh_xu",
            name = "Lính Xu",
            region = Region.BANDLE_CITY,
            secondaryRegion = Region.SHADOW_ISLES,
            type = CardType.UNIT,
            cost = 2,
            basePower = 2,
            baseHealth = 1,
            description = "Trăng Trối: Tạo trên tay 1 bản sao của ta khi Bắt Đầu Vòng Đấu tiếp theo.",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_bo_hu_khong",
            name = "Bọ Hư Không",
            region = Region.SHURIMA,
            type = CardType.UNIT,
            cost = 1,
            basePower = 1,
            baseHealth = 1,
            keywords = setOf(Keyword.EVOLVE),
            description = "Khi ở trên tay, ta có 1 đặc điểm ngẫu nhiên thay đổi mỗi vòng đấu. Khi ta được triệu hồi, ban cho ta đặc điểm đó.",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_co_nhan_belveth",
            name = "Cổ Nhân Belveth",
            region = Region.SHURIMA,
            type = CardType.UNIT,
            cost = 2,
            basePower = 3,
            baseHealth = 1,
            keywords = setOf(Keyword.SPELLSHIELD, Keyword.EVOLVE),
            description = "",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_dai_bac_hu_khong",
            name = "Đại Bác Hư Không",
            region = Region.SHURIMA,
            type = CardType.UNIT,
            cost = 4,
            basePower = 4,
            baseHealth = 4,
            keywords = setOf(Keyword.OVERWHELM, Keyword.EVOLVE),
            description = "",
            rarity = Rarity.COMMON
        ),
        CardTemplate(
            id = "card_quai_vat_hu_khong",
            name = "Quái Vật Hư Không",
            region = Region.SHURIMA,
            type = CardType.UNIT,
            cost = 9,
            basePower = 5,
            baseHealth = 5,
            keywords = setOf(Keyword.EVOLVE),
            description = "Khi ta được triệu hồi, ban cho ta tất cả đặc điểm có lợi đồng minh đã sở hữu trong trận đấu này. Khi 1 đồng minh có đặc điểm có lợi mới, ban cho ta đặc điểm đó.",
            rarity = Rarity.EPIC
        ),
        CardTemplate(
            id = "card_su_gia_bay_dan",
            name = "Sứ Giả Bầy Đàn",
            region = Region.SHURIMA,
            type = CardType.UNIT,
            cost = 6,
            basePower = 3,
            baseHealth = 3,
            keywords = setOf(Keyword.EVOLVE),
            description = "Xuất Trận: Ban cho ta và 1 bài quân đồng minh các đặc điểm có lợi của nhau.",
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ALLY,
                targetCount = 1,
                allowFewerTargets = true,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "card_noi_kinh_hoang_an_minh",
            name = "Nỗi Kinh Hoàng Ẩn Mình",
            region = Region.SHURIMA,
            type = CardType.UNIT,
            cost = 7,
            basePower = 5,
            baseHealth = 3,
            keywords = setOf(Keyword.FEARSOME, Keyword.EVOLVE),
            description = "Xuất Trận: Ta ra đòn lên 1 kẻ địch.",
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                allowFewerTargets = true,
                scope = EffectScope.SINGLE_TARGET
            ),
            rarity = Rarity.RARE
        ),
        CardTemplate(
            id = "skill_noi_kinh_hoang_an_minh",
            name = "Kinh Hoàng Tập Kích",
            region = Region.SHURIMA,
            type = CardType.SPELL,
            cost = 0,
            spellSpeed = SpellSpeed.SKILL,
            description = "Nỗi Kinh Hoàng Ẩn Mình ra đòn lên 1 kẻ địch.",
            effectType = CardEffectType.VOID_HORROR_STRIKE,
            targeting = CardTargetingSpec(
                targetType = TargetType.UNIT,
                targetSide = TargetSide.ENEMY,
                targetCount = 1,
                scope = EffectScope.SINGLE_TARGET
            ),
            isCollectibleReward = false,
            rarity = Rarity.RARE
        )
    ).associateBy { it.id } + huskTemplates.associateBy { it.id }

    val remembranceFollowerIds: List<String> = listOf(
        "card_linh_moi_tot_bung",
        "card_rong_dat",
        "card_rong_thinh_no",
        "card_sung_khung_dong_hanh",
        "card_tam_phap_ky_di",
        "card_tham_minh_ho_ve"
    )

    val improvisedWeaponIds: List<String> = listOf(
        "card_imp_scythe",
        "card_imp_pot_lid",
        "card_imp_fishing_rod",
        "card_imp_hammer",
        "card_imp_oar",
        "card_imp_trophy",
        "card_imp_torch",
        "card_imp_trident"
    )

    val reforgeFragmentIds: Map<Int, String> = mapOf(
        1 to "card_reforge_frag_1",
        2 to "card_reforge_frag_2",
        3 to "card_reforge_frag_3"
    )

    fun championSpellIdFor(championCardId: String): String? = when (championCardId) {
        "card_tryndamere" -> "card_tryndamere_battle_fury"
        "card_tahm_kench" -> "card_tahm_kench_bayou_brunch"
        "card_anivia" -> "card_anivia_harsh_winds"
        "card_jinx" -> "card_get_excited"
        "card_lux" -> "card_lux_prismatic_barrier"
        "card_yasuo" -> "card_steel_tempest"
        "card_garen" -> "card_single_combat"
        "card_ashe" -> "card_flash_freeze"
        "card_karma" -> "card_time_trick"
        "card_fiora" -> "card_riposte"
        "card_viego" -> "card_despair"
        "card_lissandra" -> "card_lissandra_entomb"
        "card_vladimir" -> "card_vladimir_truyen_mau"
        "card_zed" -> "card_zed_ao_anh_bong_dem"
        "card_xin_zhao" -> "card_xin_zhao_spell_1"
        "card_reksai" -> "card_reksai_goi_bay"
        "card_mordekaiser" -> "card_mordekaiser_vuong_quoc_tu_vong"
        "card_champ_baron_nashor", "card_baron_nashor" -> "card_baron_phuc_han"
        else -> null
    }

    fun championCardIdFor(championId: String): String =
        findChampionOrNull(championId)?.cardId ?: "card_${championId.removePrefix("champ_")}"

    fun ensureLocalized(context: android.content.Context): Boolean =
        LocalizationRepository.ensureLoaded(context)

    fun localizedKeyword(nameRef: String): LocalizedEntry? =
        LocalizationRepository.findKeywordEntry(nameRef)

    fun localizedTerm(nameRef: String): LocalizedEntry? =
        LocalizationRepository.findVocabEntry(nameRef)

    fun findCardOrNull(id: String): CardTemplate? = cards[id]
    fun findItemOrNull(id: String): ItemTemplate? = items.find { it.id == id }
    fun findPowerOrNull(id: String): PowerTemplate? =
        powers.find { it.id == id } ?: PowerCatalog.baronNashorPowers.find { it.id == id }
    fun findRelicOrNull(id: String): RelicTemplate? = relics.find { it.id == id }

    fun getCard(id: String): CardTemplate = cards[id] ?: run {
        logMissingId("card", id)
        cards.values.first()
    }
    fun getItem(id: String): ItemTemplate = items.find { it.id == id } ?: run {
        logMissingId("item", id)
        items.first()
    }
    fun getPower(id: String): PowerTemplate =
        findPowerOrNull(id) ?: run {
            logMissingId("power", id)
            powers.first()
        }
    fun getRelic(id: String): RelicTemplate = relics.find { it.id == id } ?: run {
        logMissingId("relic", id)
        relics.first()
    }

    val giantFollowersPool: List<CardTemplate> by lazy {
        listOf("card_uzgar", "card_rhasa", "card_rumul", "card_lost_soul").map { getCard(it) }
    }

    val collectibleRewardPool: List<CardTemplate> by lazy {
        cards.values.filter { it.isCollectibleReward && !it.isChampion }
    }

    val champions: List<ChampionTemplate> = listOf(
        ChampionTemplate(
            id = "champ_anivia",
            name = "Anivia",
            title = "Phượng Hoàng Băng",
            region = Region.FRELJORD,
            cardId = "card_anivia",
            archetypeSummary = "Kiểm Soát • Tăng Ngọc Năng Lượng & Phép Nguyên Tố (Khai Sáng)",
            unlockFragmentCost = 0,
            baseDeck = listOf(
                DeckCardEntry("card_anivia", 2),
                DeckCardEntry("card_wild_mystics", 2),
                DeckCardEntry("card_mortal_prophet", 2),
                DeckCardEntry("card_guardian_follower", 2),
                DeckCardEntry("card_flame_eyed_caprine", 2),
                DeckCardEntry("card_crystal_stormbird", 2),
                DeckCardEntry("card_harsh_winds", 2),
                DeckCardEntry("card_wings_of_cryophoenix", 2),
                DeckCardEntry("card_clash_of_giants", 2)
            ),
            starPowers = listOf(
                StarPowerSpec(2, "Băng Giá Tràn Trề", "+1 Năng Lượng Khởi Điểm. Nếu ngươi được Khai Sáng, thay vì việc ngươi nhận được 1 ngọc năng lượng thì đồng minh sẽ nhận được +1|+1.", 20, starCrystalCost = 2),
                StarPowerSpec(3, "Ân Huệ Mùa Đông II", "Khi ngươi sử dụng 1 Kỹ Năng hoặc bài phép Nguyên Tố, ngươi sẽ nhận được một ngọc năng lượng rỗng.", 40, starCrystalCost = 5),
                StarPowerSpec(4, "Bền Bỉ", "Khi 1 đồng minh nhận sát thương và sống sót, ban +1|+1 cho đồng minh đó.", 40, starCrystalCost = 5),
                StarPowerSpec(5, "Dòng Chảy Năng Lượng", "Bắt Đầu Trận Đấu: Nhận 1 ngọc năng lượng.", 50, starCrystalCost = 10),
                StarPowerSpec(6, "Tường Băng", "Khi kẻ địch tấn công, Đóng Băng bài quân tấn công mạnh nhất. Kẻ địch với sức mạnh bằng 0 nhận gấp đôi sát thương.", 100, novaCrystalCost = 1)
            ),
            constellationNodes = listOf(
                ConstellationMinorNode("anivia_hp", "Trái Tim Chân Băng", "+5 Máu Tối Đa Nhà Chính", 10, gemstoneCost = 5, bonusMaxHp = 5),
                ConstellationMinorNode("anivia_reroll", "Nhãn Quang Bão Tuyết", "+1 Lượt Đổi Lại", 15, gemstoneCost = 5, bonusRerolls = 1),
                ConstellationMinorNode("anivia_gold", "Kho Báu Băng Giá", "+50 Vàng Khởi Điểm", 15, gemstoneCost = 10, bonusStartingGold = 50)
            )
        ),
        ChampionTemplate(
            id = "champ_tryndamere",
            name = "Tryndamere",
            title = "Bá Vương Man Di",
            region = Region.FRELJORD,
            cardId = "card_tryndamere",
            archetypeSummary = "Tấn Công Mạnh • Cường Hóa Bộ Bài & Áp Đảo",
            unlockFragmentCost = 30,
            baseDeck = listOf(
                DeckCardEntry("card_tryndamere", 2),
                DeckCardEntry("card_elixir_of_iron", 2, listOf("item_elixir_of_skill")),
                DeckCardEntry("card_plucky_poro", 2, listOf("item_poro_attune")),
                DeckCardEntry("card_phong_han", 2, listOf("item_mana_potion", "item_farsight")),
                DeckCardEntry("card_yadulsk_snowdog", 2, listOf("item_radiant_crest")),
                DeckCardEntry("card_ruthless_boar", 2, listOf("item_pickaxe", "item_quickstrike")),
                DeckCardEntry("card_mighty_poro", 2, listOf("item_phage")),
                DeckCardEntry("card_avarosan_hearthguard", 2, listOf("item_hearth_buckler")),
                DeckCardEntry("card_glacial_saurian", 2, listOf("item_farsight"))
            ),
            starPowers = listOf(
                StarPowerSpec(1, "Lời Thề Chiến Tướng", "Đầu Vòng Đấu: Nếu ngươi có lượt tấn công, tạo trên tay 1 lá Lệnh Nhập Ngũ. Nếu đã có sẵn, giảm 2 tiêu hao của lá bài đó.", 10),
                StarPowerSpec(2, "Say Máu", "+1 Năng Lượng Khởi Điểm. Khi đồng minh tấn công, ban +1|+1 cho 1 đồng minh ngẫu nhiên trong bộ bài.", 20, starCrystalCost = 2),
                StarPowerSpec(3, "Lời Thề Chiến Tướng II", "Đầu Vòng Đấu: Tạo trên tay 1 lá Lệnh Nhập Ngũ. Nếu đã có sẵn, giảm 2 tiêu hao của lá bài đó.", 40, starCrystalCost = 5),
                StarPowerSpec(4, "Địa Hình Hiểm Trở", "Mỗi vòng đấu, lần đầu tiên Địch Thủ triệu hồi 1 bài quân, Đóng Băng bài quân đó.", 60, starCrystalCost = 10),
                StarPowerSpec(5, "Dòng Chảy Năng Lượng", "Bắt Đầu Trận Đấu: Nhận 1 ngọc năng lượng.", 80, starCrystalCost = 40),
                StarPowerSpec(6, "Hiệp Ước Huyết Thống", "Khi triệu hồi 1 đồng minh, gấp đôi chỉ số của lá đó trong vòng này. Khi xuất trận Lệnh Nhập Ngũ, Tập Hợp.", 100, novaCrystalCost = 1)
            ),
            constellationNodes = listOf(
                ConstellationMinorNode("trynd_hp", "Sinh Lực Man Di", "+5 Máu Tối Đa Nhà Chính", 10, gemstoneCost = 5, bonusMaxHp = 5),
                ConstellationMinorNode("trynd_reroll", "Nhãn Quang Chiến Trường", "+1 Lượt Đổi Lại", 15, gemstoneCost = 5, bonusRerolls = 1),
                ConstellationMinorNode("trynd_gold", "Chiến Lợi Phẩm Freljord", "+50 Vàng Khởi Điểm", 15, gemstoneCost = 10, bonusStartingGold = 50)
            )
        ),
        ChampionTemplate(
            id = "champ_tahm_kench",
            name = "Tahm Kench",
            title = "Thủy Quái Đại Vương",
            region = Region.BILGEWATER,
            cardId = "card_tahm_kench",
            archetypeSummary = "Bắt Giữ & Chịu Đòn • Tự Gây Sát Thương, Hồi Máu & Nuốt Chửng Địch",
            unlockFragmentCost = 30,
            baseDeck = listOf(
                DeckCardEntry("card_tahm_kench", 2),
                DeckCardEntry("card_crusty_codger", 2),
                DeckCardEntry("card_health_potion", 2),
                DeckCardEntry("card_boxtopus", 2),
                DeckCardEntry("card_bayou_brunch", 2),
                DeckCardEntry("card_wandering_water_spirit", 2),
                DeckCardEntry("card_lounging_lizard", 2),
                DeckCardEntry("card_razorscale_hunter", 2),
                DeckCardEntry("card_citrus_courier", 2)
            ),
            starPowers = listOf(
                StarPowerSpec(1, "Dã Tâm Trừng Phạt", "Khi 1 đồng minh nhận sát thương và sống sót, ban vĩnh viễn +1|+1 cho đồng minh đó.", 10),
                StarPowerSpec(2, "Giao Kèo Dài Hạn", "+1 Năng Lượng Khởi Đầu. Khi người chơi Bắt Giữ 1 bài quân, tạo trên tay 1 bản sao của lá bài đó và giảm 1 tiêu hao cho bản sao đó.", 20, starCrystalCost = 2),
                StarPowerSpec(3, "Dã Tâm Trừng Phạt II", "Khi 1 đồng minh nhận sát thương và sống sót, ban vĩnh viễn +2|+2 cho đồng minh đó.", 40, starCrystalCost = 5),
                StarPowerSpec(4, "Phép Thuật", "Bắt Đầu Vòng Đấu: Hồi đầy Năng Lượng Phép của người chơi.", 60, starCrystalCost = 10),
                StarPowerSpec(5, "Chòm Năng Lượng", "+1 Năng Lượng Khởi Đầu (cộng dồn với 2★ thành +2 Năng Lượng Khởi Đầu).", 80, starCrystalCost = 40),
                StarPowerSpec(6, "Yến Tiệc Vua Sông", "Nâng cấp bài phép: Tất cả lá Khẩu Vị Lạ Kỳ đổi tốc độ từ Chậm thành Nhanh. Khi Tahm Kench (Level 2) Bắt Giữ 1 kẻ địch, nhận vĩnh viễn các Từ Khóa có lợi và nhận tạm thời trong vòng đấu toàn bộ Công|Máu hiện tại của kẻ địch đó.", 100, novaCrystalCost = 1)
            ),
            constellationNodes = listOf(
                ConstellationMinorNode("tahm_hp", "Da Thịt Thủy Quái", "+5 Máu Tối Đa Nhà Chính", 10, gemstoneCost = 5, bonusMaxHp = 5),
                ConstellationMinorNode("tahm_reroll", "Mưu Lược Bilgewater", "+1 Lượt Đổi Lại", 15, gemstoneCost = 5, bonusRerolls = 1),
                ConstellationMinorNode("tahm_gold", "Kho Báu Đáy Sông", "+50 Vàng Khởi Điểm", 15, gemstoneCost = 10, bonusStartingGold = 50)
            )
        ),
        ChampionTemplate(
            id = "champ_lux",
            name = "Lux",
            title = "Tiểu Thư Ánh Sáng",
            region = Region.DEMACIA,
            cardId = "card_lux",
            archetypeSummary = "Pháp Thuật 6+ • Tạo Cầu Vồng Tối Thượng & Tăng Sức Mạnh Bài Phép",
            unlockFragmentCost = 30,
            baseDeck = listOf(
                DeckCardEntry("card_lux", 2),
                DeckCardEntry("card_mageseeker_conservator", 2),
                DeckCardEntry("card_lux_brightsteel_protector", 2),
                DeckCardEntry("card_mageseeker_persuader", 2),
                DeckCardEntry("card_vanguard_sergeant", 2),
                DeckCardEntry("card_lux_laurent_protege", 2),
                DeckCardEntry("card_succession", 2),
                DeckCardEntry("card_mageseeker_investigator", 2),
                DeckCardEntry("card_remembrance", 2)
            ),
            starPowers = listOf(
                StarPowerSpec(
                    starLevel = 2,
                    title = "Cố Gắng Hết Mình",
                    description = "+1 Năng lượng khởi đầu. Mỗi khi bạn tiêu hao đủ tổng cộng 6+ năng lượng cho bài phép (tính cộng dồn qua nhiều lá bài phép khác nhau), tạo trên tay 1 lá Hoàng Kim Giáp (Golden Aegis) tiêu hao 0.",
                    fragmentCost = 20
                ),
                StarPowerSpec(
                    starLevel = 3,
                    title = "Ánh Sáng Dẫn Lối II",
                    description = "Mỗi vòng đấu, lần đầu tiên bạn tiêu hao năng lượng để dùng bài phép, hồi lại toàn bộ lượng năng lượng (bao gồm cả năng lượng thường và năng lượng phép) tương đương với tiêu hao thực tế của bài phép đó.",
                    fragmentCost = 40
                ),
                StarPowerSpec(
                    starLevel = 4,
                    title = "Hỏa Thuật",
                    description = "Mỗi khi bạn sử dụng một bài phép bất kỳ (kể cả bài phép có tiêu hao bằng 0), gây trực tiếp 1 sát thương lên Nhà Chính của đối thủ.",
                    fragmentCost = 60,
                    starCrystalCost = 10
                ),
                StarPowerSpec(
                    starLevel = 5,
                    title = "Dòng Chảy Năng Lượng",
                    description = "Bắt đầu trận đấu: Nhận thêm 1 ngọc năng lượng (khi kết hợp cùng 2★, khởi đầu Vòng 1 với 3/3 năng lượng thường).",
                    fragmentCost = 80,
                    starCrystalCost = 40
                ),
                StarPowerSpec(
                    starLevel = 6,
                    title = "Tinh Vân Vĩnh Hằng",
                    description = "Khi đồng minh tuyên bố tấn công, tạo trên tay 1 lá Cầu Vồng Tối Thượng tiêu hao 0. Tất cả các bài phép và Kỹ năng bài quân gây sát thương của bạn được cộng thêm +1 sát thương với mỗi 6 năng lượng đã chi cho bài phép trong suốt trận đấu này.",
                    fragmentCost = 100,
                    novaCrystalCost = 1
                )
            ),
            constellationNodes = listOf(
                ConstellationMinorNode(
                    id = "lux_star_of_blessings",
                    title = "Sao Phúc Lành",
                    description = "Lá Cầu Vồng Tối Thượng (Final Spark) được gắn sẵn vật phẩm Đồng Hồ Ngưng Đọng, chuyển tốc độ thi triển từ Chậm thành Siêu Tốc (Burst).",
                    fragmentCost = 40,
                    gemstoneCost = 0
                )
            )
        ),
        ChampionTemplate(
            id = "champ_lissandra",
            name = "Lissandra",
            title = "Phù Thủy Băng",
            region = Region.FRELJORD,
            cardId = "card_lissandra",
            archetypeSummary = "Kiểm Soát & Địa Danh • Tùy Tùng Đóng Băng 8+ Tiêu Hao & Hủy Diệt Bộ Bài",
            unlockFragmentCost = 0,
            baseDeck = listOf(
                DeckCardEntry("card_lissandra", 2),
                DeckCardEntry("card_dong_bang_sieu_toc", 2),
                DeckCardEntry("card_troll_an_xac", 2),
                DeckCardEntry("card_co_dien", 2),
                DeckCardEntry("card_dau_hang_truoc_gia_lanh", 2),
                DeckCardEntry("card_chon_vui_duoi_bang", 2),
                DeckCardEntry("card_con_thinh_no_cua_freljord", 2),
                DeckCardEntry("card_loi_khan_cau_sam_set", 2),
                DeckCardEntry("card_boadir_hac_bang", 2),
                DeckCardEntry("card_yeti_vuc_tham", 2)
            ),
            starPowers = listOf(
                StarPowerSpec(
                    starLevel = 1,
                    title = "Băng Hồn Thức Tỉnh I",
                    description = "Bắt Đầu Trận Đấu: Triệu hồi 1 lá Tùy Tùng Đóng Băng.",
                    fragmentCost = 10
                ),
                StarPowerSpec(
                    starLevel = 2,
                    title = "Lãnh Chúa Băng Giá",
                    description = "+1 Ngọc Năng Lượng khởi đầu. Bắt Đầu Vòng Đấu: Tạo trên tay 1 lá Mảnh Băng (nếu đã có sẵn trên tay, giảm tiêu hao của nó đi 1).",
                    fragmentCost = 20,
                    starCrystalCost = 2
                ),
                StarPowerSpec(
                    starLevel = 3,
                    title = "Băng Hồn Thức Tỉnh II",
                    description = "Bắt Đầu Trận Đấu: Triệu hồi 2 lá Tùy Tùng Đóng Băng. Khi ngươi Đóng Băng một kẻ địch hoặc triệu hồi một Địa Danh, đẩy nhanh tất cả Địa Danh đồng minh lên 1 vòng và giảm tiêu hao của lá bài đắt nhất trên tay đi 1 (không giới hạn số lần mỗi vòng).",
                    fragmentCost = 40,
                    starCrystalCost = 5
                ),
                StarPowerSpec(
                    starLevel = 4,
                    title = "Tuyết Lở Vĩnh Cửu",
                    description = "Nếu dùng lá Mảnh Băng hồi 1 máu cho Nhà Chính và cho 1 Năng Lượng Phép mỗi khi dùng bài phép.",
                    fragmentCost = 60,
                    starCrystalCost = 10
                ),
                StarPowerSpec(
                    starLevel = 5,
                    title = "Năng Lượng Tinh Tú",
                    description = "+1 Ngọc Năng Lượng khởi đầu.",
                    fragmentCost = 80,
                    starCrystalCost = 40
                ),
                StarPowerSpec(
                    starLevel = 6,
                    title = "Quyền Năng Băng Tộc",
                    description = "Nội tại sống sót: Khi một bài quân đồng minh nhận sát thương và sống sót, ban cho nó vĩnh viễn +3|+3 (tối đa 1 lần mỗi vòng đấu trên từng bài quân). Bắt Đầu Vòng Đấu 5: Tạo trên tay 1 lá Thần Vệ Diệt Vong (giảm về 0 tiêu hao nếu đã triệu hồi 5+ đồng minh có 8+ tiêu hao trong trận). Từ Vòng Đấu 5 trở đi: Bắt Đầu Vòng Đấu đẩy nhanh tất cả Địa Danh đồng minh trên sân 2 vòng.",
                    fragmentCost = 100,
                    novaCrystalCost = 1
                )
            ),
            constellationNodes = emptyList()
        ),
        ChampionTemplate(
            id = "champ_vladimir",
            name = "Vladimir",
            title = "Thần Chết Đỏ",
            region = Region.NOXUS,
            cardId = "card_vladimir",
            archetypeSummary = "Tự Gây Sát Thương & Hút Máu • Sống Sót Nhận Sức Mạnh",
            unlockFragmentCost = 30,
            baseDeck = listOf(
                DeckCardEntry("card_vladimir", 2),
                DeckCardEntry("card_nhen_cung", 2),
                DeckCardEntry("card_huyet_hau", 2),
                DeckCardEntry("card_huyet_do", 2),
                DeckCardEntry("card_no_mau_tra_mau", 2),
                DeckCardEntry("card_huyet_giam", 2),
                DeckCardEntry("card_ke_du_cuoc_vui", 2),
                DeckCardEntry("card_quan_doan_thiet_giap", 2),
                DeckCardEntry("card_huyet_minh", 2)
            ),
            starPowers = listOf(
                StarPowerSpec(
                    starLevel = 1,
                    title = "Xung Kích Đỏ Thẫm",
                    description = "Khi một đồng minh sống sót sau sát thương do bạn gây ra, cho bài đó +2|+0 trong vòng này.",
                    fragmentCost = 10,
                    rarity = Rarity.RARE
                ),
                StarPowerSpec(
                    starLevel = 2,
                    title = "Huyết Thuật",
                    description = "+1 Năng Lượng Khởi Đầu. Khởi Đầu Vòng Đấu: Tạo 1 lá Huyết Thuật trên tay nếu bạn chưa có lá nào.",
                    fragmentCost = 20,
                    starCrystalCost = 2,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 3,
                    title = "Xung Kích Đỏ Thẫm II",
                    description = "Khi bạn đánh ra một đồng minh, hút 1 máu từ bài đó. Khi một đồng minh sống sót sau sát thương do bạn gây ra, cho bài đó +2|+0 trong vòng này.",
                    fragmentCost = 40,
                    starCrystalCost = 5,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 4,
                    title = "Nỗi Đau Bất Tận",
                    description = "Nhà Chính và các đồng minh của bạn không thể giảm xuống dưới 1 máu từ sát thương do bạn gây ra.",
                    fragmentCost = 60,
                    starCrystalCost = 10,
                    rarity = Rarity.RARE
                ),
                StarPowerSpec(
                    starLevel = 5,
                    title = "Dòng Chảy Năng Lượng",
                    description = "Khởi Đầu Trận Đấu: Nhận 1 mana khởi đầu.",
                    fragmentCost = 80,
                    starCrystalCost = 40,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 6,
                    title = "Máu Độc",
                    description = "Khi bạn gây sát thương lên Nhà Chính của mình, gây lượng sát thương tương đương lên kẻ địch yếu nhất. Khi bạn tấn công, hút 1 máu từ Nhà Chính địch với mỗi đồng minh đang tấn công.",
                    fragmentCost = 100,
                    novaCrystalCost = 1,
                    rarity = Rarity.LEGENDARY
                )
            ),
            constellationNodes = listOf(
                ConstellationMinorNode(
                    id = "vlad_bonus_star_1",
                    title = "Ngôi Sao Bổ Trợ: Thao Túng Huyết Mạch",
                    description = "Nợ Máu Trả Máu nhận Máy Quét Oracle (Tiên Đoán: chọn 1 trong 3 lá trong bộ bài, lượt sau rút lá đó). Kẻ Dự Cuộc Vui nhận Bình Năng Lượng (Giảm 1 tiêu hao).",
                    fragmentCost = 40,
                    gemstoneCost = 0
                ),
                ConstellationMinorNode(
                    id = "vlad_bonus_star_2",
                    title = "Ngôi Sao Bổ Trợ: Huyết Tự Cuồng Nộ",
                    description = "Huyết Đồ nhận Quyền Trượng Huyết Tự (Hết vòng đấu gây 1 sát thương lên ta và trao +2|+0). Quân Đoàn Thiết Giáp nhận Thu Thập Cái Ác (Xuất trận gây 3 sát thương lên tất cả đơn vị khác).",
                    fragmentCost = 40,
                    gemstoneCost = 0
                ),
                ConstellationMinorNode(
                    id = "vlad_bonus_star_3",
                    title = "Ngôi Sao Bổ Trợ: Huyết Mạch Tái Sinh",
                    description = "Khởi Đầu Vòng Đấu: Hồi 2 Máu cho Nhà Chính của bạn.",
                    fragmentCost = 40,
                    gemstoneCost = 0
                )
            )
        ),
        ChampionTemplate(
            id = "champ_zed",
            name = "Zed",
            title = "Chúa Tể Bóng Tối",
            region = Region.IONIA,
            cardId = "card_zed",
            archetypeSummary = "Đột Kích & Phân Thân Bóng Tối • Áp Lực Nhà Chính & Thu Về",
            unlockFragmentCost = 0,
            baseDeck = listOf(
                DeckCardEntry("card_zed", 2),
                DeckCardEntry("card_ao_ma", 2),
                DeckCardEntry("card_quy_du_bong_toi", 2),
                DeckCardEntry("card_dau_hieu_xuan_sang", 2),
                DeckCardEntry("card_hau_dai_vien", 2),
                DeckCardEntry("card_nghe_nhan", 2),
                DeckCardEntry("card_dau_an_tu_than", 2),
                DeckCardEntry("card_ren_hac_dao", 2),
                DeckCardEntry("card_binh_minh_va_hoang_hon", 2)
            ),
            starPowers = listOf(
                StarPowerSpec(
                    starLevel = 1,
                    title = "Thu Hoạch Bóng Đêm",
                    description = "Khi một đồng minh Phù Du (Ephemeral) chết, ban cho 1 đồng minh ngẫu nhiên trên tay +1|+1 và giảm tiêu hao của nó đi 1 (tối đa giảm 1 mỗi vòng/lá).",
                    fragmentCost = 10,
                    rarity = Rarity.RARE
                ),
                StarPowerSpec(
                    starLevel = 2,
                    title = "Ám Khí Hắc Ám",
                    description = "+1 Năng Lượng khởi đầu. Khi bạn Thu Về (Recall) một đồng minh, gây 2 sát thương lên kẻ địch yếu nhất và gắn Tử Ấn lên kẻ địch có Sức Mạnh cao nhất (nếu mục tiêu gắn Tử Ấn chết trước khi gắn sẽ chuyển sang kẻ địch khác; kẻ địch dính Tử Ấn nhận thêm 1 sát thương từ mọi nguồn).",
                    fragmentCost = 20,
                    starCrystalCost = 2,
                    rarity = Rarity.RARE
                ),
                StarPowerSpec(
                    starLevel = 3,
                    title = "Bóng Ma Phục Kích",
                    description = "Khi đồng minh Phù Du chết, ban cho tất cả đồng minh trên tay +1|+1 và giảm 1 tiêu hao cho lá đắt nhất. Khi bạn triệu hồi một đồng minh đã được giảm tiêu hao từ tay, nó lập tức Đánh kẻ địch yếu nhất (ưu tiên kẻ có dấu ấn) (đồng minh được giảm tiêu hao có ký hiệu 🌚 góc phải lá bài khi trên tay).",
                    fragmentCost = 40,
                    starCrystalCost = 5,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 4,
                    title = "Quá Khứ Đen Tối",
                    description = "Bắt đầu mỗi round Tạo 1 lá Quá Khứ Đen Tối trên tay, nếu đã có giảm 1 tiêu hao.",
                    fragmentCost = 60,
                    starCrystalCost = 10,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 5,
                    title = "Dòng Chảy Mana",
                    description = "+1 Năng Lượng khởi đầu.",
                    fragmentCost = 80,
                    starCrystalCost = 40,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 6,
                    title = "Tuyệt Kỹ Cấm Thuật",
                    description = "Kẻ địch dính Tử Ấn nhận gấp đôi sát thương và sát thương dư sẽ xuyên thẳng vào Nhà Chính địch.",
                    fragmentCost = 100,
                    novaCrystalCost = 1,
                    rarity = Rarity.LEGENDARY
                )
            ),
            constellationNodes = listOf(
                ConstellationMinorNode(
                    id = "zed_bonus_star_1",
                    title = "Ngôi Sao Bổ Trợ: Dư Âm Bóng Tối",
                    description = "Khi 1 đồng minh Cảm Tử (Phù Du) chết, gây 1 sát thương lên Nhà Chính địch.",
                    fragmentCost = 40,
                    gemstoneCost = 0
                ),
                ConstellationMinorNode(
                    id = "zed_bonus_star_2",
                    title = "Ngôi Sao Bổ Trợ: Nhát Chém Âm Ảnh",
                    description = "Nếu vòng đấu trước bạn đã gây sát thương lên Nhà Chính địch, đồng minh đầu tiên bạn triệu hồi trong vòng này sẽ gây sát thương bằng Sức Mạnh của nó lên Nhà Chính địch.",
                    fragmentCost = 40,
                    gemstoneCost = 0
                )
            )
        ),
        ChampionTemplate(
            id = "champ_xin_zhao",
            name = "Xin Zhao",
            title = "Tể Tướng Demacia",
            region = Region.DEMACIA,
            cardId = "card_xin_zhao",
            archetypeSummary = "Thách Đấu & Đột Kích • Liên Hoàn Tam Kích & Kiểm Soát Giao Tranh",
            unlockFragmentCost = 0,
            baseDeck = listOf(
                DeckCardEntry("card_xin_zhao", 2),
                DeckCardEntry("card_su_phu_nhiet_huyet", 2),
                DeckCardEntry("card_pix", 2),
                DeckCardEntry("card_lanh_chua_dang_kinh", 2),
                DeckCardEntry("card_hay_vung_vang", 2),
                DeckCardEntry("card_xin_laurent_bladekeeper", 2),
                DeckCardEntry("card_tu_choi", 2),
                DeckCardEntry("card_huou_khang_ma_thach", 2),
                DeckCardEntry("card_cithria_can_truong", 2)
            ),
            starPowers = listOf(
                StarPowerSpec(
                    starLevel = 1,
                    title = "Mũi Giáo Tiên Phong",
                    description = "Tất cả đồng minh nhận Đột Kích khi ra sân.",
                    fragmentCost = 10,
                    rarity = Rarity.RARE
                ),
                StarPowerSpec(
                    starLevel = 2,
                    title = "Bản Lĩnh Đấu Sĩ",
                    description = "+1 Năng Lượng khởi đầu. Khi một đồng minh nhận sát thương và sống sót, ban Kiên Cường cho đồng minh đó. Nếu đồng minh đó tiêu diệt được kẻ địch, ban +1|+0 và hồi đầy Máu cho đồng minh đó.",
                    fragmentCost = 20,
                    starCrystalCost = 2,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 3,
                    title = "Mũi Giáo Tiên Phong II",
                    description = "Thay thế Mũi Giáo Tiên Phong. Tất cả đồng minh nhận Đột Kích khi ra sân; nếu có sẵn Đột Kích thì nhận Song Kích. Bắt đầu trận đấu: Tạo trên tay 1 lá trang bị Trường Thương Dũng Cảm (0 tiêu hao, duy nhất 1 lá cả trận).",
                    fragmentCost = 40,
                    starCrystalCost = 5,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 4,
                    title = "Thương Thế Phá Trận",
                    description = "Khi Xin Zhao gây sát thương, kích hoạt Kỹ Năng gây 3 sát thương lên kẻ địch bị ta thách đấu và 2 sát thương lên 1 kẻ địch ngẫu nhiên (được tăng sát thương nhờ Cổ Vật và Vật Phẩm).",
                    fragmentCost = 60,
                    starCrystalCost = 10,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 5,
                    title = "Dòng Chảy Mana",
                    description = "+1 Năng Lượng khởi đầu.",
                    fragmentCost = 80,
                    starCrystalCost = 40,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 6,
                    title = "Bán Nguyệt Quét Ngang",
                    description = "Khi Xin Zhao tấn công, hắn miễn nhiễm với tất cả bài phép; đồng thời quét tất cả kẻ địch làm Choáng chúng, chỉ để lại 1 kẻ địch đang chặn hoặc được ta thách đấu (có thể vô hiệu hóa Choáng bằng Khiên Phép).",
                    fragmentCost = 100,
                    novaCrystalCost = 1,
                    rarity = Rarity.LEGENDARY
                )
            ),
            constellationNodes = emptyList()
        ),
        ChampionTemplate(
            id = "champ_reksai",
            name = "Rek'Sai",
            title = "Nữ Hoàng Hư Không",
            region = Region.SHURIMA,
            cardId = "card_reksai",
            archetypeSummary = "Rình Rập & Kẻ Rình Rập • Tăng Sức Mạnh Toàn Đội",
            unlockFragmentCost = 0,
            baseDeck = listOf(
                DeckCardEntry("card_xersai_moi_no", 2),
                DeckCardEntry("card_kiet_suc", 2),
                DeckCardEntry("card_reksai", 2),
                DeckCardEntry("card_xersai_bao_hieu", 2),
                DeckCardEntry("card_cat_lun", 2),
                DeckCardEntry("card_xerxareth", 2),
                DeckCardEntry("card_mau_trong_nuoc", 2),
                DeckCardEntry("card_xersai_pha_da", 2),
                DeckCardEntry("card_bay_dan_quai_sung", 2)
            ),
            starPowers = listOf(
                StarPowerSpec(
                    starLevel = 1,
                    title = "Tiếng Gọi Bầy Đàn",
                    description = "Mỗi vòng, lần đầu tiên bạn Tiên Đoán, triệu hồi 1 Xer'sai Mới Nở (1|1).",
                    fragmentCost = 10,
                    rarity = Rarity.RARE
                ),
                StarPowerSpec(
                    starLevel = 2,
                    title = "Di Truyền Hư Không",
                    description = "+1 Ngọc Năng Lượng khởi đầu. Khi một đồng minh Xer'sai bị tiêu diệt, ban +0|+1 cho các bản sao của nó Ở Mọi Nơi và giảm 1 tiêu hao cho các bản sao của nó trên tay.",
                    fragmentCost = 20,
                    starCrystalCost = 2,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 3,
                    title = "Bầy Đàn Tiến Hóa",
                    description = "Thay thế Tiếng Gọi Bầy Đàn. Mỗi vòng, lần đầu tiên bạn Tiên Đoán, triệu hồi 1 Xer'sai Mới Nở (1|1) và cho nó Ra Đòn kẻ địch yếu nhất. Bắt đầu vòng tiếp theo, nếu nó còn sống, ban cho nó Tiến Hóa, Ngạo Mạn và Đột Kích.",
                    fragmentCost = 40,
                    starCrystalCost = 5,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 4,
                    title = "Bản Năng Tiên Đoán",
                    description = "Bắt đầu mỗi vòng: Tạo trên tay 1 lá Bản Năng Tiên Đoán Phù Du.",
                    fragmentCost = 60,
                    starCrystalCost = 10,
                    rarity = Rarity.RARE
                ),
                StarPowerSpec(
                    starLevel = 5,
                    title = "Lãnh Địa Hư Không",
                    description = "+1 Ngọc Năng Lượng khởi đầu.",
                    fragmentCost = 80,
                    starCrystalCost = 40,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 6,
                    title = "Nữ Hoàng Hư Không",
                    description = "Bắt đầu mỗi vòng: Tạo trên tay 1 lá Tốc Hành Hư Không Phù Du. Khi Rek'Sai tấn công cùng đồng minh Xer'sai, ban +2|+2, Kiên Cường và Áp Đảo cho Rek'Sai cùng các đồng minh Xer'sai đang tấn công trong vòng này.",
                    fragmentCost = 100,
                    novaCrystalCost = 1,
                    rarity = Rarity.LEGENDARY
                )
            ),
            constellationNodes = listOf(
                ConstellationMinorNode(
                    id = "reksai_bonus_star_1",
                    title = "Ngôi Sao Bổ Trợ: Đồng Hóa Bầy Đàn",
                    description = "Bầy Đàn Quái Sừng nhận Mưu Kế Thủy Thủ (+1|+1, Rình Rập, và thuộc tộc Kẻ Rình Rập). Xer'sai Báo Hiệu nhận Thấu Thị Biến Đổi (Bắt Đầu Trận Đấu: Rút ta nếu chưa có trên tay).",
                    fragmentCost = 40,
                    gemstoneCost = 0
                ),
                ConstellationMinorNode(
                    id = "reksai_bonus_star_2",
                    title = "Ngôi Sao Bổ Trợ: Thợ Săn Hư Không",
                    description = "Xer'sai Phá Đá nhận Đao Đụng Độ (Thách Đấu). Xer'sai Mới Nở nhận Skirmisher's Sabre (Tấn Công Nhanh).",
                    fragmentCost = 40,
                    gemstoneCost = 0
                ),
                ConstellationMinorNode(
                    id = "reksai_bonus_star_3",
                    title = "Ngôi Sao Bổ Trợ: Mạch Ngầm Hư Không",
                    description = "Mỗi khi kích hoạt Rình Rập thành công, hồi 2 Máu cho Nhà Chính và ban +0|+1 cho các đồng minh Kẻ Rình Rập trên sân.",
                    fragmentCost = 40,
                    gemstoneCost = 0
                )
            )
        ),
        ChampionTemplate(
            id = "champ_mordekaiser",
            name = "Mordekaiser",
            title = "Ác Quỷ Thiết Giáp",
            region = Region.SHADOW_ISLES,
            cardId = "card_mordekaiser",
            archetypeSummary = "Bất Tử & Hồi Sinh • Vương Quốc Linh Hồn",
            unlockFragmentCost = 0,
            baseDeck = listOf(
                DeckCardEntry("card_ac_linh_xieng_xich", 2),
                DeckCardEntry("card_quan_doan_boc_pha", 2),
                DeckCardEntry("card_bua_tiec_ghe_tom", 2),
                DeckCardEntry("card_ac_quy_dam_kiem", 2),
                DeckCardEntry("card_tieng_goi_man_suong", 2),
                DeckCardEntry("card_ban_tay_chet_choc", 2),
                DeckCardEntry("card_bong_ma_co_ngu", 2),
                DeckCardEntry("card_chua_te_mallat", 2),
                DeckCardEntry("card_mordekaiser", 2)
            ),
            starPowers = listOf(
                StarPowerSpec(
                    starLevel = 1,
                    title = "Hai Lần Bị Hạ Gục",
                    description = "Đầu Vòng Đấu: Chỉ khi bạn có Lượt Tấn Công, tạo 1 lá Giáp Bất Diệt (tiêu hao 2 năng lượng) trên tay; nếu đã có sẵn trên tay, giảm tiêu hao của nó đi 1.",
                    fragmentCost = 10,
                    rarity = Rarity.RARE
                ),
                StarPowerSpec(
                    starLevel = 2,
                    title = "Ba Lần Tái Sinh",
                    description = "+1 Năng Lượng Khởi Đầu. Khi bạn hồi sinh một đồng minh, ban cho nó +2|+0 và Áp Đảo.",
                    fragmentCost = 20,
                    starCrystalCost = 2,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 3,
                    title = "Hai Lần Bị Hạ Gục II",
                    description = "Đầu Vòng Đấu: Tạo 1 lá Giáp Bất Diệt (tiêu hao 2 năng lượng) trên tay (kích hoạt mỗi vòng, không cần Lượt Tấn Công); nếu đã có sẵn trên tay, giảm tiêu hao của nó đi 1. Ban +1|+1 cho các đồng minh có từ khóa Bất Tử.",
                    fragmentCost = 40,
                    starCrystalCost = 5,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 4,
                    title = "Vương Quốc Tử Vong",
                    description = "Đầu Vòng Đấu: Tạo 1 lá Vương Quốc Tử Vong (2 mana phép Tập Trung, có Phù Du) trên tay. Mỗi lần dùng Vương Quốc Tử Vong, giảm tiêu hao của Mordekaiser trên tay đi 1. Hiệu ứng lá phép: Chọn 1 đồng minh và 1 kẻ địch; chúng ra đòn lẫn nhau. Nếu đồng minh tử trận, Hấp Thụ 1 máu từ Nhà Chính địch. Nếu kẻ địch tử trận, Hấp Thụ 1 máu từ Nhà Chính địch.",
                    fragmentCost = 60,
                    starCrystalCost = 10,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 5,
                    title = "Quân Đoàn Cõi Chết",
                    description = "+1 Năng Lượng Khởi Đầu. Khi Tấn Công: Triệu hồi 1 bản sao Phù Du của kẻ địch mạnh nhất đã bị tiêu diệt ở vòng đấu trước vào hàng tấn công.",
                    fragmentCost = 80,
                    starCrystalCost = 40,
                    rarity = Rarity.EPIC
                ),
                StarPowerSpec(
                    starLevel = 6,
                    title = "Vương Quốc Linh Hồn",
                    description = "Mỗi khi một kẻ địch hoặc đồng minh tử trận trong trận đấu, tích 1 Linh Hồn vào Vương Quốc Linh Hồn. Khi tích đủ 13 Linh Hồn, Mordekaiser lv up lên lv3 nhận Miễn nhiễm mọi loại sát thương. Mỗi kẻ địch bị Mordekaiser tiêu diệt sẽ ban cho hắn +1|0. Khi máu Nhà Chính của bạn giảm xuống còn 1, ban cho Nhà Chính trạng thái không thể nhận sát thương hay bị phá hủy 1 turn.",
                    fragmentCost = 100,
                    novaCrystalCost = 1,
                    rarity = Rarity.LEGENDARY
                )
            ),
            constellationNodes = emptyList()
        ),
        ChampionTemplate(
            id = "champ_baron_nashor",
            name = "Baron Nashor",
            title = "Chúa Tể Hư Không",
            region = Region.RUNETERRA,
            cardId = "card_champ_baron_nashor",
            archetypeSummary = "Khổng Lồ Hư Không • Bộ Bài Trùm Baron Không Cần Sức Mạnh Sao",
            unlockFragmentCost = 0,
            baseDeck = listOf(
                DeckCardEntry("card_champ_baron_nashor", 2),
                DeckCardEntry("card_dong_bang_sieu_toc", 2),
                DeckCardEntry("card_phuc_han", 2),
                DeckCardEntry("card_linh_xu", 2),
                DeckCardEntry("card_bo_hu_khong", 2),
                DeckCardEntry("card_co_nhan_belveth", 2),
                DeckCardEntry("card_dai_bac_hu_khong", 2),
                DeckCardEntry("card_quai_vat_hu_khong", 2),
                DeckCardEntry("card_su_gia_bay_dan", 2),
                DeckCardEntry("card_noi_kinh_hoang_an_minh", 2)
            ),
            starPowers = emptyList(),
            constellationNodes = emptyList()
        )
    )

    fun findChampionOrNull(id: String): ChampionTemplate? = champions.find { it.id == id }

    fun getChampion(id: String): ChampionTemplate = champions.find { it.id == id } ?: run {
        logMissingId("champion", id)
        champions.first()
    }

    private val luxLevel20DeckItems: Map<String, List<String>> = mapOf(
        "card_mageseeker_conservator" to listOf("item_studded_leather", "item_common_philosophers_stone"),
        "card_lux_brightsteel_protector" to listOf("item_common_locket_iron_solari"),
        "card_mageseeker_persuader" to listOf("item_dragon_tooth", "item_giants_belt"),
        "card_lux_laurent_protege" to listOf("item_studded_leather"),
        "card_succession" to listOf("item_empty_mana_gem"),
        "card_vanguard_sergeant" to listOf("item_savage_shield"),
        "card_mageseeker_investigator" to listOf("item_common_serrated_dirk"),
        "card_remembrance" to listOf("item_hextech_fabricator_1")
    )

    private val lissandraLevel20DeckItems: Map<String, List<String>> = mapOf(
        "card_troll_an_xac" to listOf("item_hearty_rations"),
        "card_dong_bang_sieu_toc" to listOf("item_poro_snax_spell"),
        "card_loi_khan_cau_sam_set" to listOf("item_tear_of_the_goddess"),
        "card_yeti_vuc_tham" to listOf("item_phan_chieu_dich_thuc"),
        "card_dau_hang_truoc_gia_lanh" to listOf("item_bi_kip_phap_su"),
        "card_co_dien" to listOf("item_day_chuyen_sat_solari"),
        "card_boadir_hac_bang" to listOf("item_giap_tam_tham_minh"),
        "card_con_thinh_no_cua_freljord" to listOf("item_riu_nhanh_nhen"),
        "card_chon_vui_duoi_bang" to listOf("item_tear_of_the_goddess")
    )

    private val vladimirLevel20DeckItems: Map<String, List<String>> = mapOf(
        "card_huyet_do" to listOf("item_ao_da_tan_dinh", "item_shadow_totem_rare"),
        "card_huyet_hau" to listOf("item_da_hien_triet"),
        "card_nhen_cung" to listOf("item_giants_belt"),
        "card_quan_doan_thiet_giap" to listOf("item_giants_belt", "item_dai_truong"),
        "card_huyet_giam" to listOf("item_dao_dung_do"),
        "card_huyet_minh" to listOf("item_hearty_rations"),
        "card_ke_du_cuoc_vui" to listOf("item_co_hieu_giao_tranh"),
        "card_no_mau_tra_mau" to listOf("item_trieu_hoi_huyet_do")
    )

    private val vladimirBonusStar1Items: Map<String, List<String>> = mapOf(
        "card_no_mau_tra_mau" to listOf("item_may_quet_oracle"),
        "card_ke_du_cuoc_vui" to listOf("item_mana_potion_cost")
    )

    private val vladimirBonusStar2Items: Map<String, List<String>> = mapOf(
        "card_huyet_do" to listOf("item_quyen_truong_huyet_tu"),
        "card_quan_doan_thiet_giap" to listOf("item_thu_thap_cai_ac")
    )

    private val zedLevel20DeckItems: Map<String, List<String>> = mapOf(
        "card_ao_ma" to listOf("item_elixir_of_skill"),
        "card_quy_du_bong_toi" to listOf("item_common_coralcrush_gauntlets"),
        "card_dau_hieu_xuan_sang" to listOf("item_common_locket_iron_solari"),
        "card_hau_dai_vien" to listOf("item_shadow_totem_rare"),
        "card_nghe_nhan" to listOf("item_phage"),
        "card_dau_an_tu_than" to listOf("item_mana_potion_cost"),
        "card_ren_hac_dao" to listOf("item_common_serrated_dirk", "item_studded_leather"),
        "card_binh_minh_va_hoang_hon" to listOf("item_tear_of_the_goddess")
    )

    private val xinZhaoLevel20DeckItems: Map<String, List<String>> = mapOf(
        "card_su_phu_nhiet_huyet" to listOf("item_da_hien_triet"),
        "card_pix" to listOf("item_common_resplendent_plate_armor"),
        "card_lanh_chua_dang_kinh" to listOf("item_dao_dung_do"),
        "card_hay_vung_vang" to listOf("item_binh_mau"),
        "card_xin_laurent_bladekeeper" to listOf("item_common_ancient_coin", "item_common_skirmishers_sabre"),
        "card_tu_choi" to listOf("item_tear_of_the_goddess"),
        "card_huou_khang_ma_thach" to listOf("item_hearty_rations"),
        "card_cithria_can_truong" to listOf("item_nomads_medallion_rare")
    )

    private val reksaiLevel20DeckItems: Map<String, List<String>> = mapOf(
        "card_xersai_moi_no" to listOf("item_common_pickaxe"),
        "card_kiet_suc" to listOf("item_elixir_of_skill"),
        "card_xersai_bao_hieu" to listOf("item_common_locket_iron_solari"),
        "card_cat_lun" to listOf("item_mana_potion_cost", "item_may_quet_oracle"),
        "card_xerxareth" to listOf("item_phage"),
        "card_mau_trong_nuoc" to listOf("item_tear_of_the_goddess"),
        "card_xersai_pha_da" to listOf("item_nomads_medallion_rare"),
        "card_bay_dan_quai_sung" to listOf("item_common_ancient_coin")
    )

    private val reksaiBonusStar1Items: Map<String, List<String>> = mapOf(
        "card_bay_dan_quai_sung" to listOf("item_mariners_ruse"),
        "card_xersai_bao_hieu" to listOf("item_farsight")
    )

    private val reksaiBonusStar2Items: Map<String, List<String>> = mapOf(
        "card_xersai_pha_da" to listOf("item_dao_dung_do"),
        "card_xersai_moi_no" to listOf("item_common_skirmishers_sabre")
    )

    fun applyLevelDeckItems(
        championId: String,
        baseDeck: List<DeckCardEntry>,
        championLevel: Int,
        unlockedConstellationNodes: Collection<String> = emptySet()
    ): List<DeckCardEntry> {
        if (championId == "champ_lux" && championLevel >= 20) {
            return baseDeck.map { entry ->
                val luxItems = luxLevel20DeckItems[entry.cardId].orEmpty()
                entry.copy(attachedItemIds = entry.attachedItemIds + luxItems)
            }
        }
        if (championId == "champ_lissandra") {
            if (championLevel < 20) return baseDeck
            return baseDeck.map { entry ->
                val lissItems = lissandraLevel20DeckItems[entry.cardId].orEmpty()
                entry.copy(attachedItemIds = entry.attachedItemIds + lissItems)
            }
        }
        if (championId == "champ_vladimir") {
            val hasBonus1 = unlockedConstellationNodes.contains("vlad_bonus_star_1")
            val hasBonus2 = unlockedConstellationNodes.contains("vlad_bonus_star_2")
            return baseDeck.map { entry ->
                val extra = buildList {
                    if (championLevel >= 20) addAll(vladimirLevel20DeckItems[entry.cardId].orEmpty())
                    if (hasBonus1) addAll(vladimirBonusStar1Items[entry.cardId].orEmpty())
                    if (hasBonus2) addAll(vladimirBonusStar2Items[entry.cardId].orEmpty())
                }
                if (extra.isEmpty()) entry else entry.copy(attachedItemIds = entry.attachedItemIds + extra)
            }
        }
        if (championId == "champ_zed") {
            if (championLevel < 20) return baseDeck
            return baseDeck.map { entry ->
                val zedItems = zedLevel20DeckItems[entry.cardId].orEmpty()
                if (zedItems.isEmpty()) entry else entry.copy(attachedItemIds = entry.attachedItemIds + zedItems)
            }
        }
        if (championId == "champ_xin_zhao") {
            if (championLevel < 20) return baseDeck
            return baseDeck.map { entry ->
                val xinItems = xinZhaoLevel20DeckItems[entry.cardId].orEmpty()
                if (xinItems.isEmpty()) entry else entry.copy(attachedItemIds = entry.attachedItemIds + xinItems)
            }
        }
        if (championId == "champ_reksai") {
            val hasBonus1 = unlockedConstellationNodes.contains("reksai_bonus_star_1")
            val hasBonus2 = unlockedConstellationNodes.contains("reksai_bonus_star_2")
            return baseDeck.map { entry ->
                val extra = buildList {
                    if (championLevel >= 20) addAll(reksaiLevel20DeckItems[entry.cardId].orEmpty())
                    if (hasBonus1) addAll(reksaiBonusStar1Items[entry.cardId].orEmpty())
                    if (hasBonus2) addAll(reksaiBonusStar2Items[entry.cardId].orEmpty())
                }
                if (extra.isEmpty()) entry else entry.copy(attachedItemIds = entry.attachedItemIds + extra)
            }
        }
        if (championId == "champ_mordekaiser" || championId == "champ_baron_nashor") {
            return baseDeck
        }
        return baseDeck.mapIndexed { idx, entry ->
            val bonusItems = mutableListOf<String>()
            if (championLevel >= 10 && idx == 1) bonusItems.add("item_studded_leather")
            if (championLevel >= 20 && idx == 6) bonusItems.add("item_charging_sigil")
            entry.copy(attachedItemIds = entry.attachedItemIds + bonusItems)
        }
    }

    data class ReinforcementPackage(
        val championId: String,
        val championCardId: String,
        val title: String,
        val subtitle: String,
        val cardIds: List<String>
    )

    val reinforcementPackages = listOf(
        ReinforcementPackage(
            "reinf_zed", "card_zed", "Zed — Chớp Nhoáng Bóng Đêm",
            "Tấn Công Nhanh & Phân thân Huyền Ảo",
            listOf("card_zed", "card_shadow_assassin", "card_spectral_ironhound")
        ),
        ReinforcementPackage(
            "reinf_garen", "card_garen", "Garen — Sức Mạnh Tiên Phong",
            "Hồi Phục, Thách Đấu & Đấu Tay Đôi",
            listOf("card_garen", "card_laurent_protege", "card_single_combat")
        ),
        ReinforcementPackage(
            "reinf_karma", "card_karma", "Karma — Dòng Chảy Ma Thuật",
            "Điều Hòa, Tiên Đoán & Cộng Hưởng Phép",
            listOf("card_karma", "card_time_trick", "card_prismatic_barrier")
        ),
        ReinforcementPackage(
            "reinf_viktor", "card_viktor", "Viktor — Tiến Hóa Huy Hoàng",
            "Nâng Cấp, Tiến Hóa & Từ Khóa Đa Dạng",
            listOf("card_viktor", "card_ballistic_bot", "card_void_abomination")
        ),
        ReinforcementPackage(
            "reinf_ashe", "card_ashe", "Ashe — Cung Băng Giá",
            "Kiểm soát Đóng Băng & Kết liễu Áp Đảo",
            listOf("card_ashe", "card_icevale_archer", "card_flash_freeze")
        ),
        ReinforcementPackage(
            "reinf_anivia", "card_anivia", "Anivia — Phượng Hoàng Băng",
            "Phép Nguyên Tố, Tăng Ngọc & Khổng Lồ Khai Sáng",
            listOf("card_anivia", "card_crystal_stormbird", "card_harsh_winds")
        ),
        ReinforcementPackage(
            "reinf_tryndamere", "card_tryndamere", "Tryndamere — Bá Vương Man Di",
            "Tăng Chỉ Số Bộ Bài, Poro & Thăng Cấp Bất Tử",
            listOf("card_tryndamere", "card_avarosan_hearthguard", "card_elixir_of_iron")
        ),
        ReinforcementPackage(
            "reinf_tahm_kench", "card_tahm_kench", "Tahm Kench — Thủy Quái Đại Vương",
            "Bắt Giữ Địch, Chịu Đòn Tăng Chỉ Số & Hồi Máu",
            listOf("card_tahm_kench", "card_boxtopus", "card_bayou_brunch")
        )
    )
}

fun DeckCardEntry.effectiveStats(): EffectiveCardStats {
    val card = CardCatalog.getCard(cardId)
    val items = attachedItemIds.map { CardCatalog.getItem(it) }
    return card.effectiveStats(items)
}

