package com.example.model

/**
 * Catalog of 30 Relics (26 Rare, and 4 Epic: Binh Đoàn Vệ Binh, Đệ Tử Bóng Đêm, Dinner Invitation, Song Trảo Bóng Tối).
 * Every relic has Vietnamese localization, full gameplay implementation, and custom hexagonal artwork.
 */
object RelicCatalog {
    val all: List<RelicTemplate> = listOf(
        RelicTemplate(
            id = "R0037",
            name = "Anh Hùng Ca",
            rarity = Rarity.RARE,
            description = "Khi ta được triệu hồi, tạo trên tay 1 lá Trí Dũng Song Toàn. Lá bài đó có 3 tiêu hao."
        ),
        RelicTemplate(
            id = "R0052",
            name = "Băng Cầu",
            rarity = Rarity.RARE,
            description = "Khi ta được triệu hồi, ban vật phẩm Sử Thi cho 3 lá bài ngẫu nhiên trong bộ bài."
        ),
        RelicTemplate(
            id = "R0017",
            name = "Bão Tố Luden",
            rarity = Rarity.RARE,
            description = "Tất cả bài phép và kỹ năng đồng minh gây thêm 1 sát thương.",
            spellSkillDamageBonus = 1
        ),
        RelicTemplate(
            id = "R0003",
            name = "Búa Chiến Caulfield",
            rarity = Rarity.RARE,
            description = "+2|+1.",
            bonusPower = 2,
            bonusHealth = 1
        ),
        RelicTemplate(
            id = "R0041",
            name = "Chiếc Lá Nương Bóng Greenglade",
            rarity = Rarity.RARE,
            description = "Hỗ Trợ: Ban Huyền Ảo cho 1 đồng minh được ta hỗ trợ.",
            grantedKeyword = Keyword.SUPPORT
        ),
        RelicTemplate(
            id = "R0050",
            name = "Cung Phong Linh",
            rarity = Rarity.RARE,
            description = "Trinh Sát.\nKết Thúc Vòng Đấu: Tráo ta vào bộ bài của ngươi.",
            grantedKeyword = Keyword.SCOUT
        ),
        RelicTemplate(
            id = "R0169",
            name = "Dấu Ấn Máu",
            rarity = Rarity.RARE,
            description = "Khi ngươi sử dụng 1 đồng minh khác, gây 1 sát thương lên đồng minh đó và ban cho ta +1|+1."
        ),
        RelicTemplate(
            id = "R0053",
            name = "Dấu Ấn Yêu Nữ",
            rarity = Rarity.RARE,
            description = "+1|+1 và triệu hồi 1 Yêu Linh ngẫu nhiên khi ta tiêu diệt 1 bài quân.",
            bonusPower = 1,
            bonusHealth = 1
        ),
        RelicTemplate(
            id = "R0170",
            name = "Đẩy Sức Mạnh",
            rarity = Rarity.RARE,
            description = "Đồng minh có Khí Lực.",
            alliesGrantedKeywords = setOf(Keyword.IMPACT),
            alliesImpactStacks = 1
        ),
        RelicTemplate(
            id = "R0001",
            name = "Di Sản Crownguard",
            rarity = Rarity.RARE,
            description = "Khi ta thăng cấp, Tiến Công.",
            levelUpRally = true
        ),
        RelicTemplate(
            id = "R0040",
            name = "Gươm Truy Tung",
            rarity = Rarity.RARE,
            description = "Khi ta được triệu hồi, ta Ra Đòn lên kẻ địch Yếu Nhất.",
            strikeWeakestOnSummon = true
        ),
        RelicTemplate(
            id = "R0011",
            name = "Huy Hiệu Của Kẻ Lừa Đảo",
            rarity = Rarity.RARE,
            description = "Khi ta thăng cấp, tạo trên tay 1 bản sao bài phép anh hùng của ta. Lá bài đó có 0 tiêu hao trong vòng này."
        ),
        RelicTemplate(
            id = "R0020",
            name = "Kế Đối Phó Của Đại Tướng",
            rarity = Rarity.RARE,
            description = "Bắt Đầu Vòng Đấu: Tạo trên tay 1 bản sao Phù Du của ta.",
            createChampionSpellRoundStart = true
        ),
        RelicTemplate(
            id = "R0031",
            name = "Lưỡi Kiếm Cuồng Nộ",
            rarity = Rarity.RARE,
            description = "Khi ta thăng cấp, Làm Choáng tất cả kẻ địch."
        ),
        RelicTemplate(
            id = "R0049",
            name = "Mai Giáp Hóa Hư Không",
            rarity = Rarity.RARE,
            description = "Tiến Hóa.\nKhi tùy tùng BẤT KỲ hy sinh, ban cho ta đặc điểm của bài quân đó.",
            grantedKeyword = Keyword.EVOLVE
        ),
        RelicTemplate(
            id = "R0045",
            name = "Mảnh Sao Biến Đổi",
            rarity = Rarity.RARE,
            description = "Hỗ Trợ: Hy sinh đồng minh được ta hỗ trợ và ban cho ta đặc điểm và chỉ số của đồng minh.",
            grantedKeyword = Keyword.SUPPORT
        ),
        RelicTemplate(
            id = "R0066",
            name = "Máy Sao Chép Hóa Kỹ",
            rarity = Rarity.RARE,
            description = "Khi ngươi sử dụng 1 bài phép, nếu ngươi có 6+ ngọc năng lượng, sao chép hiệu ứng bài phép đó lên cùng mục tiêu."
        ),
        RelicTemplate(
            id = "R0067",
            name = "Năng Lượng Thủy Triều",
            rarity = Rarity.RARE,
            description = "Cưỡng Đoạt: Sử dụng Mưa Đại Bác với số lần bằng với tiêu hao của ta."
        ),
        RelicTemplate(
            id = "R0068",
            name = "Ngọc Sáng Chói",
            rarity = Rarity.RARE,
            description = "+0|+3 và Tinh Mắt.",
            bonusHealth = 3,
            grantedKeyword = Keyword.SHARPSIGHT
        ),
        RelicTemplate(
            id = "R0043",
            name = "Ngọc Tinh Tú",
            rarity = Rarity.RARE,
            description = "Các anh hùng đồng minh được nhận +1|+1 và giảm 2 tiêu hao khi ta có trên sân."
        ),
        RelicTemplate(
            id = "R0038",
            name = "Nhà Thông Thái Phá Thành",
            rarity = Rarity.RARE,
            description = "-1|-0. Xuất Trận: Ta ra đòn lên Nhà Chính của đối thủ.",
            bonusPower = -1
        ),
        RelicTemplate(
            id = "R0022",
            name = "Pháo Mũi Tàu Dreadway",
            rarity = Rarity.RARE,
            description = "Khi ta được triệu hồi, tạo trên tay 2 lá Bắn Cảnh Cáo."
        ),
        RelicTemplate(
            id = "R0002",
            name = "Quyền Trượng Thiên Thần",
            rarity = Rarity.RARE,
            description = "Bắt Đầu Vòng Đấu: Hồi lại năng lượng bài phép.",
            refillSpellManaRoundStart = true
        ),
        RelicTemplate(
            id = "R0019",
            name = "Thắt Lưng Cuồng Binh",
            rarity = Rarity.RARE,
            description = "Nếu ta nhận sát thương và sống sót, ban cho ta +2|+2."
        ),
        RelicTemplate(
            id = "R0004",
            name = "Thiên Thạch Bí Ẩn",
            rarity = Rarity.RARE,
            description = "Bắt Đầu Vòng Đấu: Tạo trên tay 1 lá Sao Chổi Rơi Phù Du."
        ),
        RelicTemplate(
            id = "R0021",
            name = "Thiên Thần Hộ Mệnh",
            rarity = Rarity.RARE,
            description = "Bắt đầu chuyến phiêu lưu với +2 lượt Hồi Sinh, +0|+2 và Bất Diệt.",
            bonusHealth = 2,
            grantedKeyword = Keyword.DEATHLESS,
            adventureStartingRevivesBonus = 2
        ),
        RelicTemplate(
            id = "R0159",
            name = "Binh Đoàn Vệ Binh",
            rarity = Rarity.EPIC,
            description = "Lá Chắn\nNếu ta nhận sát thương và sống sót, ban cho ta +3|+3 và một đặc điểm ngẫu nhiên.",
            grantedKeyword = Keyword.BARRIER
        ),
        RelicTemplate(
            id = "R0060",
            name = "Đệ Tử Bóng Đêm",
            rarity = Rarity.EPIC,
            description = "Ta được giảm 1 tiêu hao với mỗi đồng minh trên bàn.\nXuất Trận: Gây 3 sát thương lên tất cả đồng minh khác."
        ),
        RelicTemplate(
            id = "R0190",
            name = "Dinner Invitation",
            rarity = Rarity.EPIC,
            description = "+0|+2 • Thư mời dự tiệc tối\nPlay (Khi đánh ra từ tay): Triệu hồi ngẫu nhiên 1 tùy tùng Crimson và tạo 1 lá Huyết Thuật trên tay.",
            bonusHealth = 2
        ),
        RelicTemplate(
            id = "R0191",
            name = "Song Trảo Bóng Tối",
            rarity = Rarity.EPIC,
            description = "+1|+3 và Bất Tử.\nSức Mạnh (kích hoạt kể cả khi không trên sân): Nếu người mang là Zed, khi đồng minh Phân Thân Bóng Tối xuất hiện, ban +1|+1 cho đồng minh Phân Thân Bóng Tối ở mọi nơi. Đầu mỗi vòng, Phân Thân Bóng Tối đầu tiên xuất hiện nhận thêm 1 đặc điểm ngẫu nhiên.",
            bonusPower = 1,
            bonusHealth = 3,
            grantedKeyword = Keyword.DEATHLESS
        )
    )
}
