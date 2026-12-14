package com.example.model

import com.example.util.AppLogger

object AdventureCatalog {

    private const val TAG = "AdventureCatalog"

    internal var missingIdObserver: ((id: String) -> Unit)? = null

    private fun logMissingAdventure(id: String) {
        missingIdObserver?.invoke(id)
        AppLogger.e(TAG, "Invalid or missing adventure ID requested: '$id'")
    }

    val adventures: List<AdventureConfig> = listOf(
        AdventureConfig(
            id = "adv_demacia_outskirts",
            name = "Vùng Ngoại Ô Demacia",
            region = Region.DEMACIA,
            starRating = 0.5f,
            difficultyLabel = "0.5★ Cơ Bản",
            description = "Tuần tra vùng biên giới đá bạc của Demacia và thách thức Đội Tiên Phong Bất Khuất.",
            bossName = "Garen, Sức Mạnh Demacia",
            rewardXp = 250,
            rewardFragments = 15,
            mutators = emptyList(),
            mapNodes = listOf(
                MapNode(
                    id = "d_start", act = 1, row = 0, column = 1, type = NodeType.START,
                    title = "Cổng Biên Giới", subtitle = "Khởi đầu hành trình",
                    nextNodeIds = listOf("d_power_1")
                ),
                MapNode(
                    id = "d_power_1", act = 1, row = 1, column = 1, type = NodeType.POWER_NODE,
                    title = "Đền Thờ Quyết Tâm", subtitle = "Chọn 1 trong 3 Sức Mạnh",
                    nextNodeIds = listOf("d_fight_1a", "d_fight_1b")
                ),
                MapNode(
                    id = "d_fight_1a", act = 1, row = 2, column = 0, type = NodeType.COMBAT,
                    title = "Trinh Sát Tiên Phong", subtitle = "Giao Chiến Tiêu Chuẩn",
                    enemyName = "Trung Đội Trinh Sát", enemyPowerTitle = "Sẵn Sàng Đội Hình",
                    enemyPowerDescription = "Bài quân địch nhận +1|+0 khi tấn công.",
                    enemyMaxHp = 15, enemyStartingMana = 1,
                    enemyDeckCardIds = listOf("card_cithria", "card_brightsteel_protector", "card_greenfang_warden", "card_single_combat"),
                    goldReward = 70, nextNodeIds = listOf("d_reinf_1")
                ),
                MapNode(
                    id = "d_fight_1b", act = 1, row = 2, column = 2, type = NodeType.COMBAT,
                    title = "Tuần Tra Đá Kháng Ma", subtitle = "Giao Chiến Tiêu Chuẩn",
                    enemyName = "Vệ Binh Thạch Kháng Ma", enemyPowerTitle = "Phòng Hộ Đá",
                    enemyPowerDescription = "Kẻ địch khởi đầu với +5 Máu Tối Đa.",
                    enemyMaxHp = 18, enemyStartingMana = 1,
                    enemyDeckCardIds = listOf("card_cithria", "card_petricite_broadwing", "card_laurent_protege", "card_prismatic_barrier"),
                    goldReward = 75, nextNodeIds = listOf("d_shop_1")
                ),
                MapNode(
                    id = "d_reinf_1", act = 1, row = 3, column = 0, type = NodeType.REINFORCEMENT_NODE,
                    title = "Hiệu Triệu Đồng Minh", subtitle = "Chọn Tướng Tiếp Viện",
                    nextNodeIds = listOf("d_midboss")
                ),
                MapNode(
                    id = "d_shop_1", act = 1, row = 3, column = 2, type = NodeType.SHOP_NODE,
                    title = "Thương Nhân Lang Thang", subtitle = "Mua Bài & Trang Bị",
                    nextNodeIds = listOf("d_midboss")
                ),
                MapNode(
                    id = "d_midboss", act = 1, row = 4, column = 1, type = NodeType.MID_BOSS,
                    title = "Luxanna Crownguard", subtitle = "Trùm Giữa Chặng 1",
                    enemyName = "Lux (Trùm Phụ)", enemyPowerTitle = "Khiên Lăng Kính",
                    enemyPowerDescription = "Đầu Vòng Đấu: Bài quân địch mạnh nhất nhận Lá Chắn.",
                    enemyMaxHp = 22, enemyStartingMana = 2,
                    enemyDeckCardIds = listOf("card_lux", "card_brightsteel_protector", "card_cithria", "card_prismatic_barrier", "card_golden_aegis"),
                    goldReward = 110, nextNodeIds = listOf("d_heal_2", "d_chest_2")
                ),
                MapNode(
                    id = "d_heal_2", act = 2, row = 5, column = 0, type = NodeType.HEALER_NODE,
                    title = "Trạm Dừng Cánh Bạc", subtitle = "Hồi Máu hoặc Xóa Bài",
                    nextNodeIds = listOf("d_boss")
                ),
                MapNode(
                    id = "d_chest_2", act = 2, row = 5, column = 2, type = NodeType.ITEM_CHEST,
                    title = "Kho Vũ Khí", subtitle = "Gắn Trang Bị Vào Bài",
                    nextNodeIds = listOf("d_boss")
                ),
                MapNode(
                    id = "d_boss", act = 2, row = 6, column = 1, type = NodeType.FINAL_BOSS,
                    title = "Garen, Sức Mạnh Demacia", subtitle = "Trùm Cuối",
                    enemyName = "Garen", enemyPowerTitle = "Vì Demacia!",
                    enemyPowerDescription = "Địch khởi đầu 2 Năng Lượng. Mỗi 2 vòng, toàn bộ quân địch nhận +1|+1.",
                    enemyMaxHp = 28, enemyStartingMana = 2,
                    enemyDeckCardIds = listOf("card_garen", "card_cithria", "card_laurent_protege", "card_radiant_guardian", "card_single_combat", "card_golden_aegis"),
                    goldReward = 200, nextNodeIds = emptyList()
                )
            )
        ),
        AdventureConfig(
            id = "adv_ionia_woods",
            name = "Rừng Linh Hồn Ionia",
            region = Region.IONIA,
            starRating = 1.5f,
            difficultyLabel = "1.5★ Tiêu Chuẩn",
            description = "Băng qua khu rừng hoa linh thiêng được canh giữ bởi sát thủ bóng tối và kiếm sư cổ xưa.",
            bossName = "Karma, Kẻ Được Khai Sáng",
            rewardXp = 450,
            rewardFragments = 20,
            mutators = listOf(
                GlobalMutator("mut_spirit_breeze", "Gió Linh Hồn", "Đầu Vòng Đấu: Cả hai bên nhận 1 Năng Lượng Phép.")
            ),
            mapNodes = listOf(
                MapNode(
                    id = "i_start", act = 1, row = 0, column = 1, type = NodeType.START,
                    title = "Đường Mòn Hoa Đào", subtitle = "Tiến vào Rừng Linh Hồn",
                    nextNodeIds = listOf("i_power_1")
                ),
                MapNode(
                    id = "i_power_1", act = 1, row = 1, column = 1, type = NodeType.POWER_NODE,
                    title = "Tế Đàn Tâm Linh", subtitle = "Chọn 1 trong 3 Sức Mạnh",
                    nextNodeIds = listOf("i_fight_1a", "i_fight_1b")
                ),
                MapNode(
                    id = "i_fight_1a", act = 1, row = 2, column = 0, type = NodeType.COMBAT,
                    title = "Môn Đồ Bóng Đêm", subtitle = "Giao Tranh Huyền Ảo",
                    enemyName = "Ám Ảnh Kinkou", enemyPowerTitle = "Lối Đi Vô Hình",
                    enemyPowerDescription = "Bài quân Huyền Ảo của địch có +1|+0.",
                    enemyMaxHp = 20, enemyStartingMana = 2,
                    enemyDeckCardIds = listOf("card_shadow_assassin", "card_kinkou_student", "card_sumpworks_mapper", "card_steel_tempest"),
                    goldReward = 80, nextNodeIds = listOf("i_event_1")
                ),
                MapNode(
                    id = "i_fight_1b", act = 1, row = 2, column = 2, type = NodeType.ELITE_COMBAT,
                    title = "Võ Đường Kiếm Vũ", subtitle = "Chạm Trán Tinh Anh",
                    enemyName = "Kiếm Sư Tỷ Thí", enemyPowerTitle = "Huấn Luyện Cuồng Phong",
                    enemyPowerDescription = "Đầu Vòng Đấu: Địch làm Choáng bài quân yếu nhất của bạn mỗi 2 vòng.",
                    enemyMaxHp = 24, enemyStartingMana = 2,
                    enemyDeckCardIds = listOf("card_fae_blader", "card_shadow_assassin", "card_steel_tempest", "card_concussive_palm"),
                    goldReward = 110, nextNodeIds = listOf("i_reinf_1")
                ),
                MapNode(
                    id = "i_event_1", act = 1, row = 3, column = 0, type = NodeType.NARRATIVE_EVENT,
                    title = "Miếu Thì Thầm", subtitle = "Lựa Chọn Rủi Ro & Phần Thưởng",
                    nextNodeIds = listOf("i_midboss")
                ),
                MapNode(
                    id = "i_reinf_1", act = 1, row = 3, column = 2, type = NodeType.REINFORCEMENT_NODE,
                    title = "Lãng Khách Đồng Hành", subtitle = "Chọn Tướng Tiếp Viện",
                    nextNodeIds = listOf("i_midboss")
                ),
                MapNode(
                    id = "i_midboss", act = 1, row = 4, column = 1, type = NodeType.MID_BOSS,
                    title = "Zed, Chúa Tể Bóng Tối", subtitle = "Trùm Giữa Chặng 1",
                    enemyName = "Zed", enemyPowerTitle = "Phân Thân Bóng Tối",
                    enemyPowerDescription = "Bài quân tấn công của địch nhận +1|+1 khi ra đòn.",
                    enemyMaxHp = 28, enemyStartingMana = 2,
                    enemyDeckCardIds = listOf("card_zed", "card_shadow_assassin", "card_spectral_ironhound", "card_steel_tempest"),
                    goldReward = 130, nextNodeIds = listOf("i_shop_2", "i_heal_2")
                ),
                MapNode(
                    id = "i_shop_2", act = 2, row = 5, column = 0, type = NodeType.SHOP_NODE,
                    title = "Thương Nhân Linh Giới", subtitle = "Mua Bài, Trang Bị & Sức Mạnh",
                    nextNodeIds = listOf("i_boss")
                ),
                MapNode(
                    id = "i_heal_2", act = 2, row = 5, column = 2, type = NodeType.HEALER_NODE,
                    title = "Suối Nguồn Tĩnh Lặng", subtitle = "Hồi Máu hoặc Xóa Bài",
                    nextNodeIds = listOf("i_boss")
                ),
                MapNode(
                    id = "i_boss", act = 2, row = 6, column = 1, type = NodeType.FINAL_BOSS,
                    title = "Karma, Kẻ Được Khai Sáng", subtitle = "Trùm Cuối",
                    enemyName = "Karma", enemyPowerTitle = "Hòa Hợp Khai Sáng",
                    enemyPowerDescription = "Địch khởi đầu 3 Năng Lượng và hồi 1 Máu Nhà Chính mỗi khi dùng phép.",
                    enemyMaxHp = 35, enemyStartingMana = 3,
                    enemyDeckCardIds = listOf("card_karma", "card_kinkou_student", "card_shadow_assassin", "card_concussive_palm", "card_prismatic_barrier"),
                    goldReward = 250, nextNodeIds = emptyList()
                )
            )
        ),
        AdventureConfig(
            id = "adv_zaun_foundry",
            name = "Xưởng Đúc Piltover & Zaun",
            region = Region.PILTOVER_ZAUN,
            starRating = 3.0f,
            difficultyLabel = "3.0★ Tinh Anh",
            description = "Đột nhập nhà máy cơ khí của Viktor nơi đầy rẫy người máy Nâng Cấp và bẫy Nấm Độc.",
            bossName = "Viktor, Sứ Giả Máy Móc",
            rewardXp = 750,
            rewardFragments = 25,
            mutators = listOf(
                GlobalMutator("mut_glorious_assembly", "Dây Chuyền Huy Hoàng", "Quân của cả hai bên nhận +1|+0 mỗi khi dùng lá bài được tạo ra hoặc bài phép.")
            ),
            mapNodes = listOf(
                MapNode(
                    id = "z_start", act = 1, row = 0, column = 1, type = NodeType.START,
                    title = "Thang Máy Hố Sâu", subtitle = "Tiến xuống lòng đất Zaun",
                    nextNodeIds = listOf("z_power_1")
                ),
                MapNode(
                    id = "z_power_1", act = 1, row = 1, column = 1, type = NodeType.POWER_NODE,
                    title = "Lõi Hextech", subtitle = "Chọn 1 trong 3 Sức Mạnh",
                    nextNodeIds = listOf("z_fight_1a", "z_fight_1b")
                ),
                MapNode(
                    id = "z_fight_1a", act = 1, row = 2, column = 0, type = NodeType.COMBAT,
                    title = "Băng Hóa Chất", subtitle = "Sát Thương & Nấm Độc",
                    enemyName = "Băng Đội Bom", enemyPowerTitle = "Đạn Dược Bất Ổn",
                    enemyPowerDescription = "Bài quân địch nhận Khí Lực 1.",
                    enemyMaxHp = 26, enemyStartingMana = 2,
                    enemyDeckCardIds = listOf("card_boomcrew_rookie", "card_zaunite_urchin", "card_mystic_shot", "card_teemo_puffcaps"),
                    goldReward = 95, nextNodeIds = listOf("z_chest_1")
                ),
                MapNode(
                    id = "z_fight_1b", act = 1, row = 2, column = 2, type = NodeType.ELITE_COMBAT,
                    title = "Đội Tuần Tra Cơ Khí", subtitle = "Giao Tranh Tinh Anh",
                    enemyName = "Phi Đội Đạn Đạo", enemyPowerTitle = "Nâng Cấp Hextech",
                    enemyPowerDescription = "Kẻ địch khởi đầu với 3 Năng Lượng.",
                    enemyMaxHp = 30, enemyStartingMana = 3,
                    enemyDeckCardIds = listOf("card_ballistic_bot", "card_void_abomination", "card_get_excited", "card_ruthless_raider"),
                    goldReward = 130, nextNodeIds = listOf("z_shop_1")
                ),
                MapNode(
                    id = "z_chest_1", act = 1, row = 3, column = 0, type = NodeType.ITEM_CHEST,
                    title = "Tủ Đồ Nhà Phát Minh", subtitle = "Gắn Trang Bị Vào Bài",
                    nextNodeIds = listOf("z_midboss")
                ),
                MapNode(
                    id = "z_shop_1", act = 1, row = 3, column = 2, type = NodeType.SHOP_NODE,
                    title = "Chợ Trời Hóa Chủ", subtitle = "Mua Bài & Trang Bị",
                    nextNodeIds = listOf("z_midboss")
                ),
                MapNode(
                    id = "z_midboss", act = 1, row = 4, column = 1, type = NodeType.MID_BOSS,
                    title = "Jinx, Khẩu Pháo Nổi Loạn", subtitle = "Trùm Giữa Chặng 1",
                    enemyName = "Jinx (Đối Thủ)", enemyPowerTitle = "Mưa Tên Lửa",
                    enemyPowerDescription = "Đầu Vòng Đấu: Gây 1 sát thương lên Nhà Chính của bạn.",
                    enemyMaxHp = 34, enemyStartingMana = 3,
                    enemyDeckCardIds = listOf("card_jinx", "card_boomcrew_rookie", "card_zaunite_urchin", "card_get_excited", "card_mystic_shot"),
                    goldReward = 160, nextNodeIds = listOf("z_reinf_2", "z_heal_2")
                ),
                MapNode(
                    id = "z_reinf_2", act = 2, row = 5, column = 0, type = NodeType.REINFORCEMENT_NODE,
                    title = "Cảnh Vệ Piltover", subtitle = "Chọn Tướng Tiếp Viện",
                    nextNodeIds = listOf("z_boss")
                ),
                MapNode(
                    id = "z_heal_2", act = 2, row = 5, column = 2, type = NodeType.HEALER_NODE,
                    title = "Trạm Y Tế Dã Chiến", subtitle = "Hồi Máu hoặc Xóa Bài",
                    nextNodeIds = listOf("z_boss")
                ),
                MapNode(
                    id = "z_boss", act = 2, row = 6, column = 1, type = NodeType.FINAL_BOSS,
                    title = "Viktor, Sứ Giả Máy Móc", subtitle = "Trùm Cuối",
                    enemyName = "Viktor", enemyPowerTitle = "Tiến Hóa Huy Hoàng",
                    enemyPowerDescription = "Địch khởi đầu 3 Năng Lượng. Bài quân địch nhận +1|+1 và từ khóa ngẫu nhiên!",
                    enemyMaxHp = 45, enemyStartingMana = 3,
                    enemyDeckCardIds = listOf("card_viktor", "card_ballistic_bot", "card_void_abomination", "card_rekindled_knight", "card_get_excited"),
                    goldReward = 320, nextNodeIds = emptyList()
                )
            )
        ),
        AdventureConfig(
            id = "adv_targon_nightmare",
            name = "Ác Mộng Đỉnh Targon",
            region = Region.TARGON,
            starRating = 4.5f,
            difficultyLabel = "4.5★ Ác Mộng",
            description = "Chinh phục đỉnh trời đầy thực thể vũ trụ, Lời Nguyền và Aurelion Sol.",
            bossName = "Aurelion Sol, Ác Long Thượng Giới",
            rewardXp = 1200,
            rewardFragments = 40,
            mutators = listOf(
                GlobalMutator("mut_celestial_might", "Hiểm Họa Vũ Trụ", "Kẻ địch khởi đầu với 4 Năng Lượng!"),
                GlobalMutator("mut_nightmare_curse", "Dư Âm Ác Mộng", "Trùm Cuối yểm Lời Nguyền Áp Chế lên tay bạn.")
            ),
            mapNodes = listOf(
                MapNode(
                    id = "t_start", act = 1, row = 0, column = 1, type = NodeType.START,
                    title = "Chân Núi Targon", subtitle = "Bắt đầu hành trình Ác Mộng",
                    nextNodeIds = listOf("t_power_1")
                ),
                MapNode(
                    id = "t_power_1", act = 1, row = 1, column = 1, type = NodeType.POWER_NODE,
                    title = "Mạch Năng Lượng Thiên Giới", subtitle = "Chọn Sức Mạnh Cao Cấp",
                    nextNodeIds = listOf("t_fight_1a", "t_fight_1b")
                ),
                MapNode(
                    id = "t_fight_1a", act = 1, row = 2, column = 0, type = NodeType.ELITE_COMBAT,
                    title = "Chiến Binh Solari", subtitle = "Đột Kích Hừng Đông",
                    enemyName = "Tiên Phong Solari", enemyPowerTitle = "Bình Minh Rực Cháy",
                    enemyPowerDescription = "Địch khởi đầu 4 Năng Lượng. Bài quân địch có +1|+1.",
                    enemyMaxHp = 35, enemyStartingMana = 4,
                    enemyDeckCardIds = listOf("card_solari_soldier", "card_radiant_guardian", "card_petricite_broadwing", "card_golden_aegis"),
                    goldReward = 130, nextNodeIds = listOf("t_event_1")
                ),
                MapNode(
                    id = "t_fight_1b", act = 1, row = 2, column = 2, type = NodeType.ELITE_COMBAT,
                    title = "Oan Hồn Bóng Tối", subtitle = "Bất Tử & Đáng Sợ",
                    enemyName = "Quân Đoàn Bóng Ma", enemyPowerTitle = "Nỗi Kinh Hoàng Bất Tử",
                    enemyPowerDescription = "Địch khởi đầu 4 Năng Lượng.",
                    enemyMaxHp = 35, enemyStartingMana = 4,
                    enemyDeckCardIds = listOf("card_rekindled_knight", "card_spectral_ironhound", "card_void_abomination", "card_flash_freeze"),
                    goldReward = 135, nextNodeIds = listOf("t_shop_1")
                ),
                MapNode(
                    id = "t_event_1", act = 1, row = 3, column = 0, type = NodeType.NARRATIVE_EVENT,
                    title = "Tế Đàn Tinh Tú", subtitle = "Hiến Tế Máu Đổi Sức Mạnh Sử Thi",
                    nextNodeIds = listOf("t_midboss")
                ),
                MapNode(
                    id = "t_shop_1", act = 1, row = 3, column = 2, type = NodeType.SHOP_NODE,
                    title = "Thương Nhân Tinh Tú", subtitle = "Nâng Cấp Cao Cấp",
                    nextNodeIds = listOf("t_midboss")
                ),
                MapNode(
                    id = "t_midboss", act = 1, row = 4, column = 1, type = NodeType.MID_BOSS,
                    title = "Ashe, Nữ Hoàng Băng Giá", subtitle = "Trùm Giữa Chặng 1",
                    enemyName = "Ashe (Ác Mộng)", enemyPowerTitle = "Mùa Đông Vô Tận",
                    enemyPowerDescription = "Địch khởi đầu 4 Năng Lượng. Đầu Vòng Đấu: Đóng Băng đồng minh mạnh nhất.",
                    enemyMaxHp = 42, enemyStartingMana = 4,
                    enemyDeckCardIds = listOf("card_ashe", "card_icevale_archer", "card_ruthless_raider", "card_flash_freeze"),
                    goldReward = 190, nextNodeIds = listOf("t_power_2", "t_heal_2")
                ),
                MapNode(
                    id = "t_power_2", act = 2, row = 5, column = 0, type = NodeType.POWER_NODE,
                    title = "Phúc Lành Tinh Vân", subtitle = "Chọn Sức Mạnh Bổ Sung",
                    nextNodeIds = listOf("t_boss")
                ),
                MapNode(
                    id = "t_heal_2", act = 2, row = 5, column = 2, type = NodeType.HEALER_NODE,
                    title = "Thánh Điện Mặt Trăng", subtitle = "Hồi Máu hoặc Xóa Bài",
                    nextNodeIds = listOf("t_boss")
                ),
                MapNode(
                    id = "t_boss", act = 2, row = 6, column = 1, type = NodeType.FINAL_BOSS,
                    title = "Aurelion Sol", subtitle = "Trùm Cuối Ác Mộng",
                    enemyName = "Aurelion Sol", enemyPowerTitle = "Đấng Sáng Tạo Sao",
                    enemyPowerDescription = "Địch khởi đầu 4 Năng Lượng. Đầu Vòng Đấu: Quân địch nhận +1|+1 & yểm Áp Chế.",
                    enemyMaxHp = 60, enemyStartingMana = 4,
                    enemyDeckCardIds = listOf("card_aurelion_sol", "card_rekindled_knight", "card_void_abomination", "card_radiant_guardian", "card_golden_aegis"),
                    goldReward = 500, nextNodeIds = emptyList()
                )
            )
        ),
        AdventureConfig(
            id = "adv_shadow_isles_5star",
            name = "Màn Sương Hắc Diệt",
            region = Region.SHADOW_ISLES,
            starRating = 5.0f,
            difficultyLabel = "5.0★ Ác Mộng",
            description = "Chuyến hành trình 14 chặng xuyên màn sương Quần Đảo Bóng Đêm: vượt qua kiếm trận của Fiora (B278) và đối đầu Hắc Vương Viego (B197).",
            bossName = "Hắc Vương Viego",
            rewardXp = 900,
            rewardFragments = 50,
            mutators = listOf(
                GlobalMutator(
                    id = "mut_deadly",
                    name = "Chí Tử",
                    description = "Địch triệu hồi bài quân nhận +50% Sức Mạnh & Máu (làm tròn lên) và sát thương bài phép địch tăng gấp đôi."
                ),
                GlobalMutator(
                    id = "mut_shadow_mist",
                    name = "Sương Biến Ảo",
                    description = "Đầu Vòng Đấu, nếu địch giữ Biểu Tượng Tấn Công, triệu hồi 1 Màn Sương Xâm Chiếm và ban +1|+1 cho mọi Màn Sương ở mọi nơi."
                )
            ),
            mapNodes = listOf(
                MapNode(
                    id = "s5_start", act = 1, row = 0, column = 1, type = NodeType.SHOP_NODE,
                    title = "Trạm Khởi Đầu", subtitle = "Khởi đầu hành trình 5★",
                    nextNodeIds = listOf("s5_b204")
                ),
                MapNode(
                    id = "s5_b204", act = 1, row = 1, column = 1, type = NodeType.COMBAT,
                    title = "Tiền Đồn Hoàng Gia", subtitle = "Chặng 2 — Đội Vệ Binh",
                    enemyName = "B204 — Đội Vệ Binh",
                    enemyPowerTitle = "Sức Mạnh Hoàng Gia",
                    enemyPowerDescription = "Khi một đồng minh nhận thêm chỉ số từ lá bài khác, ban cho nó +1|+1.",
                    enemyMaxHp = 35,
                    enemyStartingMana = 4,
                    enemyDeckCardIds = listOf(
                        "card_cithria",
                        "card_fleetfeather_tracker",
                        "card_brightsteel_protector",
                        "card_battle_chef",
                        "card_vanguard_defender",
                        "card_laurent_bladekeeper",
                        "card_badgerbear"
                    ),
                    goldReward = 120,
                    nextNodeIds = listOf("s5_b118")
                ),
                MapNode(
                    id = "s5_b118", act = 1, row = 2, column = 1, type = NodeType.COMBAT,
                    title = "Lãnh Địa Nhện Độc", subtitle = "Chặng 3 — Bầy Nhện Bóng Đêm",
                    enemyName = "B118 — Bầy Nhện Bóng Đêm",
                    enemyPowerTitle = "Lưới Nhện Rình Rập",
                    enemyPowerDescription = "Đầu Vòng Đấu: Nếu bạn chưa có Nhện, triệu hồi 1 Nhện (1|1). Khi 1 Nhện đồng minh hy sinh, gây 1 sát thương lên Nhà Chính địch.",
                    enemyMaxHp = 35,
                    enemyStartingMana = 4,
                    enemyDeckCardIds = listOf(
                        "card_hapless_aristocrat",
                        "card_frenzied_skitterer",
                        "card_arachnoid_horror",
                        "card_fading_icon",
                        "card_crawling_sensation",
                        "card_skittering_recluse",
                        "card_evershade_stalker"
                    ),
                    goldReward = 130,
                    nextNodeIds = listOf("s5_heal_1")
                ),
                MapNode(
                    id = "s5_heal_1", act = 1, row = 3, column = 1, type = NodeType.HEALER_NODE,
                    title = "Thánh Đường Trị Liệu I", subtitle = "Hồi +10 Máu Nhà Chính",
                    healAmount = 10,
                    nextNodeIds = listOf("s5_b277")
                ),
                MapNode(
                    id = "s5_b277", act = 1, row = 4, column = 1, type = NodeType.COMBAT,
                    title = "Vòng Xoáy Thống Khổ", subtitle = "Chặng 5 — Ác Linh Camavor",
                    enemyName = "B277 — Ác Linh Camavor",
                    enemyPowerTitle = "Lời Nguyền Thống Khổ",
                    enemyPowerDescription = "Tất cả đơn vị nhận +1|+1 khi đồng minh hy sinh trong vòng này.",
                    enemyMaxHp = 35,
                    enemyStartingMana = 4,
                    enemyDeckCardIds = listOf(
                        "card_fading_icon",
                        "card_hapless_aristocrat",
                        "card_old_timer",
                        "card_black_spear_custom",
                        "card_ephemeral_copy_spell",
                        "card_camavoran_soldier",
                        "card_camavoran_dragon"
                    ),
                    goldReward = 140,
                    nextNodeIds = listOf("s5_fiora")
                ),
                MapNode(
                    id = "s5_fiora", act = 1, row = 5, column = 1, type = NodeType.MID_BOSS,
                    title = "Đỉnh Cao Quyết Đấu — Fiora", subtitle = "Chặng 6 — Trùm Phụ",
                    enemyName = "B278 — Fiora",
                    enemyPowerTitle = "Bậc Thầy Kiếm Thuật",
                    enemyPowerDescription = "Bắt Đầu Trận Đấu: Triệu hồi 1 Fiora. Khi đồng minh có Thách Đấu tấn công, ban cho nó +2|+2 và Kiên Cường trong vòng này.",
                    enemyMaxHp = 45,
                    enemyStartingMana = 4,
                    enemyDeckCardIds = listOf(
                        "card_antler_hound",
                        "card_fiora",
                        "card_riposte",
                        "card_single_combat",
                        "card_laurent_protege",
                        "card_golden_aegis",
                        "card_rangers_resolve"
                    ),
                    goldReward = 220,
                    nextNodeIds = listOf("s5_heal_2"),
                    enemyModifiers = listOf(
                        GlobalMutator(
                            id = "mod_lethal_temp_hp_expiry",
                            name = "Máu Tạm Thời Hết Hạn",
                            description = "Buff máu tạm thời của địch khi hết vòng sẽ trừ trực tiếp vào máu hiện tại."
                        )
                    )
                ),
                MapNode(
                    id = "s5_heal_2", act = 2, row = 6, column = 1, type = NodeType.HEALER_NODE,
                    title = "Thánh Đường Trị Liệu II", subtitle = "Hồi đầy 100% Máu Nhà Chính",
                    isFullHeal = true,
                    nextNodeIds = listOf("s5_b184")
                ),
                MapNode(
                    id = "s5_b184", act = 2, row = 7, column = 1, type = NodeType.COMBAT,
                    title = "Cổng Trấn Thủ — Tiana", subtitle = "Chặng 8 — Tiana Crownguard",
                    enemyName = "B184 — Tiana Crownguard",
                    enemyPowerTitle = "Lá Chắn Thép Demacia",
                    enemyPowerDescription = "Khi một đồng minh nhận sát thương và sống sót, ban cho nó +1|+1.",
                    enemyMaxHp = 35,
                    enemyStartingMana = 4,
                    enemyDeckCardIds = listOf(
                        "card_cithria",
                        "card_fleetfeather_tracker",
                        "card_brightsteel_protector",
                        "card_tiana_crownguard",
                        "card_tough_poro",
                        "card_dawnspeakers",
                        "card_laurent_bladekeeper"
                    ),
                    goldReward = 160,
                    nextNodeIds = listOf("s5_champ_item")
                ),
                MapNode(
                    id = "s5_champ_item", act = 2, row = 8, column = 1, type = NodeType.ITEM_CHEST,
                    title = "Rương Vật Phẩm Anh Hùng", subtitle = "Gắn Vật Phẩm cho Anh Hùng",
                    isChampionItemNode = true,
                    nextNodeIds = listOf("s5_shop_2")
                ),
                MapNode(
                    id = "s5_shop_2", act = 2, row = 9, column = 1, type = NodeType.SHOP_NODE,
                    title = "Cửa Hàng Chiến Thuật", subtitle = "Mua Bài & Nâng Cấp",
                    nextNodeIds = listOf("s5_b178")
                ),
                MapNode(
                    id = "s5_b178", act = 2, row = 10, column = 1, type = NodeType.COMBAT,
                    title = "Nghĩa Địa Camavor", subtitle = "Chặng 11 — Hồn Ma Camavor",
                    enemyName = "B178 — Hồn Ma Camavor",
                    enemyPowerTitle = "Đoàn Quân Bất Tử",
                    enemyPowerDescription = "Bắt Đầu Trận Đấu: Triệu hồi 1 Kẻ Dẫn Dắt Linh Hồn. Kết Thúc Vòng Đấu: Hồi sinh 1 đồng minh đã chết trong vòng này (tối đa 1).",
                    enemyMaxHp = 40,
                    enemyStartingMana = 4,
                    enemyDeckCardIds = listOf(
                        "card_soul_shepherd",
                        "card_shark_chariot",
                        "card_stygian_onlooker",
                        "card_pesky_specter",
                        "card_fading_icon",
                        "card_hapless_aristocrat",
                        "card_stirred_spirits"
                    ),
                    goldReward = 180,
                    nextNodeIds = listOf("s5_heal_3")
                ),
                MapNode(
                    id = "s5_heal_3", act = 2, row = 11, column = 1, type = NodeType.HEALER_NODE,
                    title = "Thánh Đường Trị Liệu III", subtitle = "Hồi +15 Máu Nhà Chính",
                    healAmount = 15,
                    nextNodeIds = listOf("s5_event_1")
                ),
                MapNode(
                    id = "s5_event_1", act = 2, row = 12, column = 1, type = NodeType.NARRATIVE_EVENT,
                    title = "Đài Tưởng Niệm Hắc Ám", subtitle = "Sự Kiện Bí Ẩn",
                    nextNodeIds = listOf("s5_viego")
                ),
                MapNode(
                    id = "s5_viego", act = 2, row = 13, column = 1, type = NodeType.FINAL_BOSS,
                    title = "Hắc Vương Viego", subtitle = "Chặng 14 — Trùm Cuối",
                    enemyName = "B197 — Viego",
                    enemyPowerTitle = "Hoàng Đế Thống Trị",
                    enemyPowerDescription = "Bắt Đầu Trận Đấu: Triệu hồi 1 Viego. Đầu Vòng Đấu: Triệu hồi 1 bản sao Cảm Tử của tùy tùng mạnh nhất của bạn đã chết ở vòng trước.",
                    enemyMaxHp = 60,
                    enemyStartingMana = 5,
                    enemyDeckCardIds = listOf(
                        "card_hapless_aristocrat",
                        "card_fading_icon",
                        "card_camavoran_soldier",
                        "card_black_spear_custom",
                        "card_camavoran_dragon",
                        "card_possession",
                        "card_invasive_hydravine"
                    ),
                    goldReward = 600,
                    nextNodeIds = emptyList()
                )
            )
        ),
        AdventureConfig(
            id = "adv_custom_item_sandbox",
            name = "Phòng Tập Vật Phẩm (Custom)",
            region = Region.PILTOVER_ZAUN,
            starRating = 0f,
            difficultyLabel = "Custom Sandbox",
            description = "Bản đồ tùy chỉnh tự do thêm quân/phép, gắn mọi vật phẩm (Thường, Hiếm, Sử Thi) lên bài và đấu thử ngay với 10 Năng Lượng khởi điểm.",
            bossName = "Hình Nhân Khổng Lồ",
            rewardXp = 0,
            rewardFragments = 0,
            mutators = emptyList(),
            isSandbox = true,
            mapNodes = listOf(
                MapNode(
                    id = "sb_start", act = 1, row = 0, column = 1, type = NodeType.START,
                    title = "Cổng Phòng Tập", subtitle = "Tự do chọn bất kỳ chặng nào",
                    nextNodeIds = listOf("sb_workshop", "sb_power", "sb_shop")
                ),
                MapNode(
                    id = "sb_workshop", act = 1, row = 1, column = 0, type = NodeType.ITEM_CHEST,
                    title = "Xưởng Gắn Item", subtitle = "Gắn mọi item & thêm bài",
                    nextNodeIds = listOf("sb_dummy_basic", "sb_dummy_army")
                ),
                MapNode(
                    id = "sb_power", act = 1, row = 1, column = 1, type = NodeType.POWER_NODE,
                    title = "Kho Sức Mạnh", subtitle = "Chọn Sức Mạnh thử combo",
                    nextNodeIds = listOf("sb_dummy_basic", "sb_dummy_army")
                ),
                MapNode(
                    id = "sb_shop", act = 1, row = 1, column = 2, type = NodeType.SHOP_NODE,
                    title = "Cửa Hàng Vô Hạn", subtitle = "Mua bài & item (9999V)",
                    nextNodeIds = listOf("sb_dummy_army")
                ),
                MapNode(
                    id = "sb_dummy_basic", act = 2, row = 2, column = 0, type = NodeType.COMBAT,
                    title = "Hình Nhân Cơ Bản", subtitle = "Test chỉ số & kỹ năng",
                    enemyName = "Hình Nhân Tập Bắn",
                    enemyPowerTitle = "Mục Tiêu Cố Định",
                    enemyPowerDescription = "Kẻ địch yếu để thử nghiệm sát thương, sao chép và chỉ số.",
                    enemyMaxHp = 30,
                    enemyStartingMana = 1,
                    enemyDeckCardIds = listOf("card_spiderling", "card_lonely_poro", "card_tough_poro"),
                    goldReward = 500,
                    nextNodeIds = listOf("sb_dummy_boss")
                ),
                MapNode(
                    id = "sb_dummy_army", act = 2, row = 2, column = 2, type = NodeType.ELITE_COMBAT,
                    title = "Đội Quân Đối Kháng", subtitle = "Test Bắt Giữ / Giao Đấu",
                    enemyName = "Đội Hình Thử Nghiệm",
                    enemyPowerTitle = "Phản Công Tiêu Chuẩn",
                    enemyPowerDescription = "Có nhiều đơn vị mạnh để thử Bắt Giữ, Đóng Băng và Dấu Ấn Kẻ Trừng Phạt.",
                    enemyMaxHp = 45,
                    enemyStartingMana = 3,
                    enemyDeckCardIds = listOf(
                        "card_badgerbear",
                        "card_vanguard_cavalry",
                        "card_laurent_protege",
                        "card_single_combat",
                        "card_mystic_shot"
                    ),
                    goldReward = 500,
                    nextNodeIds = listOf("sb_dummy_boss")
                ),
                MapNode(
                    id = "sb_dummy_boss", act = 2, row = 3, column = 1, type = NodeType.MID_BOSS,
                    title = "Hình Nhân Khổng Lồ", subtitle = "Trận test tổng hợp • 80 Máu",
                    enemyName = "Hình Nhân Khổng Lồ",
                    enemyPowerTitle = "Bền Bỉ Thử Nghiệm",
                    enemyPowerDescription = "Nhà Chính 80 Máu và quân hạng nặng để kiểm tra combo tối đa.",
                    enemyMaxHp = 80,
                    enemyStartingMana = 4,
                    enemyDeckCardIds = listOf(
                        "card_uzgar",
                        "card_badgerbear",
                        "card_radiant_guardian",
                        "card_single_combat",
                        "card_mystic_shot"
                    ),
                    goldReward = 1000,
                    nextNodeIds = emptyList()
                )
            )
        ),
        AdventureConfig(
            id = "adv_baron_nashor",
            name = "Hang Baron Nashor",
            region = Region.RUNETERRA,
            starRating = 5.5f,
            difficultyLabel = "5.5★ Ác Mộng",
            description = "Chặng đường Hư Không khởi đầu với +2 bản sao mỗi lá trong bộ bài, 2 lần chọn Sức Mạnh chuyên biệt, rương vật phẩm bộ bài, rương vật phẩm Tướng và trận quyết chiến Trùm Cuối Baron Nashor.",
            bossName = "Baron Nashor",
            rewardXp = 1100,
            rewardFragments = 25,
            mutators = listOf(
                GlobalMutator(
                    id = "mut_deadly",
                    name = "Chí Tử",
                    description = "Khi Địch Thủ triệu hồi 1 bài quân, ban cho nó một nửa chỉ số của bản thân, làm tròn lên. Bài phép và kỹ năng của Địch Thủ gây gấp đôi sát thương."
                ),
                GlobalMutator(
                    id = "mut_baron_minions",
                    name = "Quái Lính",
                    description = "Bài quân của Địch Thủ có +0|+4, Kích Động, và 2 Khí Lực."
                )
            ),
            customPowerPoolIds = PowerCatalog.baronNashorPowerIds,
            mapNodes = listOf(
                MapNode(
                    id = "bn_start", act = 1, row = 0, column = 1, type = NodeType.START,
                    title = "Cửa Hang Baron", subtitle = "Khởi hành",
                    nextNodeIds = listOf("bn_power_1")
                ),
                MapNode(
                    id = "bn_power_1", act = 1, row = 1, column = 1, type = NodeType.POWER_NODE,
                    title = "Sức Mạnh Baron I", subtitle = "Chọn 1 Sức Mạnh đặc biệt",
                    nextNodeIds = listOf("bn_power_2")
                ),
                MapNode(
                    id = "bn_power_2", act = 1, row = 2, column = 1, type = NodeType.POWER_NODE,
                    title = "Sức Mạnh Baron II", subtitle = "Chọn thêm 1 Sức Mạnh đặc biệt",
                    nextNodeIds = listOf("bn_deck_item")
                ),
                MapNode(
                    id = "bn_deck_item", act = 1, row = 3, column = 1, type = NodeType.ITEM_CHEST,
                    title = "Kho Báu Bộ Bài", subtitle = "Gắn Item ngẫu nhiên cho 1 quân trong bộ bài",
                    isChampionItemNode = false,
                    nextNodeIds = listOf("bn_champ_item")
                ),
                MapNode(
                    id = "bn_champ_item", act = 1, row = 4, column = 1, type = NodeType.ITEM_CHEST,
                    title = "Kho Báu Anh Hùng", subtitle = "Chọn Vật Phẩm cho Tướng",
                    isChampionItemNode = true,
                    nextNodeIds = listOf("bn_boss")
                ),
                MapNode(
                    id = "bn_boss", act = 2, row = 5, column = 1, type = NodeType.FINAL_BOSS,
                    title = "Baron Nashor", subtitle = "Trùm Cuối • Hang Baron",
                    enemyName = "Baron Nashor",
                    enemyPowerTitle = "Vực Thẳm",
                    enemyPowerDescription = "Bắt Đầu Trận Đấu: Địch Thủ triệu hồi Baron Nashor. Khi Baron Nashor bị tiêu diệt, ngươi thắng.",
                    enemyMaxHp = 1000,
                    enemyStartingMana = 5,
                    enemyDeckCopiesPerCard = 5,
                    enemyDeckCardIds = listOf(
                        "card_dong_bang_sieu_toc",
                        "card_phuc_han",
                        "card_linh_xu",
                        "card_bo_hu_khong",
                        "card_co_nhan_belveth",
                        "card_dai_bac_hu_khong",
                        "card_quai_vat_hu_khong",
                        "card_su_gia_bay_dan",
                        "card_noi_kinh_hoang_an_minh"
                    ),
                    goldReward = 600,
                    nextNodeIds = emptyList()
                )
            )
        )
    )

    fun findAdventureOrNull(id: String): AdventureConfig? = adventures.find { it.id == id }

    fun getAdventure(id: String): AdventureConfig =
        adventures.find { it.id == id } ?: run {
            logMissingAdventure(id)
            adventures.first()
        }
}
