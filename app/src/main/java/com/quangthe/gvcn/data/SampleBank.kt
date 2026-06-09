package com.quangthe.gvcn.data

object SampleBank {

    val subjectRemarksBank = mapOf(
        "Tiếng Việt" to mapOf(
            ExcelKeywords.GRADE_T to listOf(
                "Đọc lưu loát, diễn cảm; hiểu sâu sắc nội dung và ý nghĩa của văn bản.",
                "Viết bài văn mạch lạc, bố cục rõ ràng, sử dụng từ ngữ sinh động, giàu hình ảnh.",
                "Sử dụng linh hoạt các biện pháp nghệ thuật (so sánh, nhân hóa) trong làm văn.",
                "Nắm vững các quy tắc về từ và câu, viết đúng chính tả và trình bày sạch đẹp.",
                "Tự tin trong giao tiếp, biết cách bày bày ý kiến cá nhân một cách thuyết phục.",
                "Vốn từ phong phú, biết vận dụng các thành ngữ, tục ngữ phù hợp vào bài viết.",
                "Có kỹ năng tóm tắt văn bản và phân tích nhân vật rất tốt.",
                "Sáng tạo trong việc viết các đoạn văn tưởng tượng và kể chuyện.",
                "Nắm chắc các kiểu câu (kể, hỏi, cảm, khiến) và sử dụng đúng ngữ cảnh.",
                "Có thói quen đọc sách và ghi chép những điều tâm đắc vào sổ tay văn học."
            ),
            ExcelKeywords.GRADE_H to listOf(
                "Đọc to, rõ ràng, trôi chảy; nắm được nội dung chính của bài học.",
                "Viết đúng trọng tâm yêu cầu của đề bài, câu văn đủ ý, đúng ngữ pháp.",
                "Biết cách sử dụng các dấu câu phù hợp và ít mắc lỗi chính tả.",
                "Nêu được cảm nhận cá nhân về các chi tiết trong văn bản.",
                "Tham gia tích cực vào các hoạt động thảo luận nhóm và phát biểu ý kiến.",
                "Biết tìm từ đồng nghĩa, trái nghĩa để mở rộng vốn từ.",
                "Viết chữ rõ ràng, trình bày bài cẩn thận and đầy đủ.",
                "Nắm vững cấu trúc bài văn kể chuyện, miêu tả cơ bản.",
                "Có ý thức rèn luyện thêm về cách dùng từ gợi tả.",
                "Hoàn thành tốt các yêu cầu về luyện từ và câu trên lớp."
            ),
            ExcelKeywords.GRADE_C to listOf(
                "Đọc còn chậm, đôi khi chưa hiểu hết nội dung văn bản.",
                "Bài văn còn ngắn, diễn đạt ý còn lúng túng, hay lặp từ.",
                "Còn mắc lỗi chính tả nhiều, cần chú ý quy tắc viết hoa.",
                "Cần rèn luyện thêm kỹ năng đặt câu và trình bày bài viết."
            )
        ),
        "Toán" to mapOf(
            ExcelKeywords.GRADE_T to listOf(
                "Nắm vững kiến thức về phân số và số thập phân; thực hiện tính toán rất nhanh.",
                "Giải thành thạo các bài toán về tỉ số, tỉ lệ và các dạng toán điển hình (Tổng-Tỉ, Hiệu-Tỉ).",
                "Tư duy logic tốt, biết cách giải quyết các bài toán về diện tích, thể tích các hình hình học.",
                "Tính nhẩm tốt, thực hiện các phép tính phức tạp with độ chính xác cao.",
                "Biết cách phân tích và xử lý dữ liệu từ các bảng số liệu và biểu đồ.",
                "Luôn tìm tòi những cách giải hay và sáng tạo cho các bài toán khó.",
                "Sử dụng thành thạo các đơn vị đo lường và biết cách chuyển đổi chính xác.",
                "Có kỹ năng trình bày bài giải khoa học, lập luận chặt chẽ và rõ ràng.",
                "Nắm chắc các tính chất của phép tính để vận dụng tính nhanh, tính thuận tiện.",
                "Vận dụng sáng tạo kiến thức toán học để giải quyết các vấn đề thực tiễn hàng ngày."
            ),
            ExcelKeywords.GRADE_H to listOf(
                "Nắm được kiến thức cơ bản về số học và hình học theo chương trình.",
                "Thực hiện đúng các phép tính cộng, trừ, nhân, chia trong phạm vi đã học.",
                "Giải được các bài toán có lời văn ở mức độ cơ bản và trung bình.",
                "Nhận biết đúng các hình hình học và thuộc các công thức tính chu vi, diện tích.",
                "Biết cách đổi các đơn vị đo lường thông dụng.",
                "Có ý thức làm bài đầy đủ và cẩn thận trong trình bày.",
                "Cần chú ý hơn khi làm các bài toán liên quan đến số thập phân.",
                "Thực hiện tốt các bài tập rèn luyện tính toán trên lớp.",
                "Biết cách kiểm tra lại kết quả sau khi làm bài.",
                "Hoàn thành các yêu cầu học tập dưới sự hướng dẫn của giáo viên."
            ),
            ExcelKeywords.GRADE_C to listOf(
                "Thực hiện phép tính còn hay sai sót, đặc biệt là nhân, chia.",
                "Chưa nắm vững cách giải các dạng toán điển hình, cần hỗ trợ thêm.",
                "Kỹ năng giải toán hình học còn hạn chế, hay nhầm lẫn công thức.",
                "Cần dành nhiều thời gian hơn để rèn luyện kỹ năng tính toán cơ bản."
            )
        ),
        "Khoa học" to mapOf(
            ExcelKeywords.GRADE_T to listOf(
                "Ham hiểu biết, nắm chắc các kiến thức về sự biến đổi của chất và năng lượng.",
                "Giải thích tốt các hiện tượng tự nhiên dựa trên kiến thức khoa học đã học.",
                "Có kỹ năng quan sát, làm thí nghiệm và rút ra kết luận chính xác.",
                "Vận dụng tốt kiến thức vào việc giữ gìn sức khỏe và bảo vệ môi trường.",
                "Có ý thức tuyên truyền việc sử dụng tiết kiệm năng lượng cho bạn bè và gia đình."
            ),
            ExcelKeywords.GRADE_H to listOf(
                "Nắm được các kiến thức cơ bản về con người, sức khỏe, vật chất và năng lượng.",
                "Biết cách phòng tránh một số bệnh thông thường và giữ gìn vệ sinh.",
                "Hoàn thành các bài tập thực hành và quan sát theo yêu cầu.",
                "Có ý thức bảo vệ môi trường xung quanh nơi ở và trường học.",
                "Tham gia tích cực vào các tiết học thực nghiệm trên lớp."
            ),
            ExcelKeywords.GRADE_C to listOf(
                "Chưa ghi nhớ tốt các kiến thức khoa học trọng tâm.",
                "Kỹ năng làm thí nghiệm còn lúng túng, chưa tự tin.",
                "Cần chú ý hơn trong các tiết học để nắm vững hiện tượng tự nhiên."
            )
        ),
        "LS&ĐL" to mapOf(
            ExcelKeywords.GRADE_T to listOf(
                "Ghi nhớ tốt các sự kiện, nhân vật lịch sử và đặc điểm địa lý các vùng miền.",
                "Sử dụng thành thạo bản đồ, lược đồ và tranh ảnh lịch sử để khai thác kiến thức.",
                "Có kiến thức sâu rộng về truyền thống văn hóa và lịch sử dựng nước, giữ nước.",
                "Phân tích tốt mối liên hệ giữa điều kiện tự nhiên và hoạt động sản xuất của con người.",
                "Tự hào về quê hương đất nước và có ý thức giữ gìn các di tích lịch sử."
            ),
            ExcelKeywords.GRADE_H to listOf(
                "Nêu được các sự kiện lịch sử tiêu biểu và vị trí địa lý các khu vực chính.",
                "Biết cách sử dụng bản đồ và các phương tiện hỗ trợ học tập cơ bản.",
                "Hoàn thành các nội dung học tập và trả lời đúng các câu hỏi củng cố kiến thức.",
                "Nắm được đặc điểm tự nhiên và một số hoạt động kinh tế của nước ta.",
                "Có thái độ học tập nghiêm túc và yêu thích môn học."
            ),
            ExcelKeywords.GRADE_C to listOf(
                "Còn nhầm lẫn giữa các sự kiện lịch sử và các mốc thời gian.",
                "Kỹ năng đọc bản đồ còn yếu, chưa xác định đúng các vị trí địa lý.",
                "Cần tập trung hơn để nắm vững kiến thức trọng tâm của bài học."
            )
        ),
        "Đạo đức" to mapOf(
            ExcelKeywords.GRADE_T to listOf(
                "Luôn gương mẫu thực hiện các chuẩn mực đạo đức, lễ phép với người trên.",
                "Có tinh thần trách nhiệm cao, tích cực giúp đỡ bạn bè và tham gia việc lớp.",
                "Biết tôn trọng sự khác biệt và có thái độ ứng xử văn minh nơi công cộng.",
                "Luôn trung thực, dũng cảm nhận lỗi và có ý thức sửa lỗi tốt.",
                "Tích cực tham gia các hoạt động nhân đạo và bảo vệ quyền trẻ em."
            ),
            ExcelKeywords.GRADE_H to listOf(
                "Thực hiện đúng các nội quy của nhà trường và xã hội.",
                "Biết cư xử đúng mực với mọi người xung quanh.",
                "Hoàn thành các nhiệm vụ được giao và có ý thức tự giác học tập.",
                "Biết phân biệt các hành vi đúng, sai trong cuộc sống hàng ngày.",
                "Có tinh thần đoàn kết và yêu thương bạn bè."
            ),
            ExcelKeywords.GRADE_C to listOf(
                "Đôi khi còn chưa tự giác trong việc thực hiện nội quy trường lớp.",
                "Cần rèn luyện thêm về kỹ năng giao tiếp và thái độ ứng xử.",
                "Cần được nhắc nhở thường xuyên về việc thực hiện các chuẩn mực đạo đức."
            )
        ),
        "Tiếng Anh" to mapOf(
            ExcelKeywords.GRADE_T to listOf(
                "Phát âm chuẩn, ngữ điệu tự nhiên; tự tin giao tiếp với giáo viên nước ngoài.",
                "Sử dụng linh hoạt các cấu trúc ngữ pháp và vốn từ vựng phong phú.",
                "Có khả năng nghe hiểu tốt và viết được các đoạn văn ngắn theo chủ đề.",
                "Phản xạ ngôn ngữ nhanh nhẹn, tích cực tham gia các hoạt động trò chơi tiếng Anh.",
                "Sáng tạo trong việc thuyết trình về các chủ đề quen thuộc bằng tiếng Anh."
            ),
            ExcelKeywords.GRADE_H to listOf(
                "Nắm vững các từ vựng và mẫu câu cơ bản theo chương trình.",
                "Nghe hiểu được các yêu cầu và mẩu hội thoại đơn giản.",
                "Đọc trôi chảy và viết đúng chính tả các từ đã học.",
                "Có ý thức luyện tập phát âm và tham gia các hoạt động trên lớp.",
                "Hoàn thành tốt các bài tập trong sách giáo khoa."
            ),
            ExcelKeywords.GRADE_C to listOf(
                "Vốn từ vựng còn hạn chế, phát âm chưa chính xác.",
                "Còn rụt rè, chưa dám thực hành nói tiếng Anh.",
                "Cần dành nhiều thời gian hơn để ôn tập và luyện nghe ở nhà."
            )
        ),
        "Tin học & Công nghệ" to mapOf(
            ExcelKeywords.GRADE_T to listOf(
                "Sử dụng thành thạo phần mềm thiết kế, trình chiếu và soạn thảo văn bản.",
                "Có tư duy lập trình cơ bản và sáng tạo trong việc tạo ra các sản phẩm số.",
                "Biết cách tìm kiếm và khai thác thông tin an toàn trên Internet.",
                "Thực hiện tốt các quy trình thiết kế kỹ thuật và lắp ráp mô hình công nghệ.",
                "Có ý thức bảo vệ thông tin cá nhân và thiết bị công nghệ."
            ),
            ExcelKeywords.GRADE_H to listOf(
                "Biết sử dụng các chức năng cơ bản của máy tính và các phần mềm học tập.",
                "Hoàn thành các bài tập thực hành theo đúng quy trình hướng dẫn.",
                "Hiểu được lợi ích và tác hại của Internet đối với trẻ em.",
                "Lắp ráp được các mô hình kỹ thuật đơn giản theo mẫu.",
                "Có thái độ học tập tích cực trong giờ thực hành."
            ),
            ExcelKeywords.GRADE_C to listOf(
                "Thao tác với chuột và bàn phím còn chậm, chưa nắm vững quy trình.",
                "Chưa tập trung trong giờ học lý thuyết, dẫn đến khó khăn khi thực hành.",
                "Cần sự hướng dẫn tỉ mỉ hơn của giáo viên trong các hoạt động kỹ thuật."
            )
        ),
        "Giáo dục thể chất" to mapOf(
            ExcelKeywords.GRADE_T to listOf(
                "Thực hiện các động tác kỹ thuật chính xác, đúng tư thế và đẹp mắt.",
                "Có thể lực tốt, tích cực và sáng tạo trong các trò chơi vận động.",
                "Luôn gương mẫu, có tinh thần đồng đội cao và hỗ trợ bạn trong tập luyện.",
                "Nắm vững quy tắc các môn thể thao và vận dụng linh hoạt.",
                "Có ý thức tự giác rèn luyện thân thể mỗi ngày."
            ),
            ExcelKeywords.GRADE_H to listOf(
                "Hoàn thành các bài tập thể dục và động tác đội hình đội ngũ.",
                "Tham gia tích cực vào các hoạt động vận động và trò chơi trên lớp.",
                "Biết cách giữ vệ sinh sân tập và tuân thủ các quy định an toàn.",
                "Có sức khỏe ổn định và thực hiện được các yêu cầu rèn luyện cơ bản.",
                "Có tinh thần hợp tác tốt with bạn bè trong khi tập luyện."
            ),
            ExcelKeywords.GRADE_C to listOf(
                "Thực hiện các động tác chưa đúng kỹ thuật, còn chậm so với yêu cầu.",
                "Thể lực còn hạn chế, hay mệt mỏi trong quá trình tập luyện.",
                "Cần tích cực hơn trong các hoạt động vận động tập thể."
            )
        ),
        "Nghệ thuật" to mapOf(
            ExcelKeywords.GRADE_T to listOf(
                "Có năng khiếu nổi bật về âm nhạc hoặc mỹ thuật; sản phẩm sáng tạo độc đáo.",
                "Hát đúng nhạc, đúng lời và biết cách biểu diễn diễn cảm, tự tin.",
                "Sử dụng màu sắc hài hòa, bố cục tranh vẽ sinh động và giàu ý tưởng.",
                "Biết cảm thụ cái đẹp và chia sẻ cảm xúc về các tác phẩm nghệ thuật.",
                "Hoàn thành các sản phẩm thủ công, tạo hình có tính thẩm mỹ cao."
            ),
            ExcelKeywords.GRADE_H to listOf(
                "Hát đúng nhạc, thuộc lời và tham gia nhiệt tình các hoạt động văn nghệ.",
                "Vẽ tranh đúng chủ đề, màu sắc rõ ràng và trình bày sạch đẹp.",
                "Biết cách sử dụng các vật liệu nghệ thuật để tạo ra sản phẩm theo yêu cầu.",
                "Có ý thức giữ gìn dụng cụ học tập và trân trọng sản phẩm của bạn.",
                "Tự tin trình bày ý tưởng về tác phẩm nghệ thuật của mình."
            ),
            ExcelKeywords.GRADE_C to listOf(
                "Chưa thuộc lời bài hát hoặc vẽ tranh còn sơ sài, thiếu màu sắc.",
                "Kỹ năng tạo hình và sử dụng màu sắc còn hạn chế.",
                "Cần tập trung và nỗ lực hơn trong các tiết học năng khiếu."
            )
        ),
        "HĐ Trải nghiệm" to mapOf(
            ExcelKeywords.GRADE_T to listOf(
                "Chủ động, sáng tạo trong việc lập kế hoạch và thực hiện các nhiệm vụ nhóm.",
                "Có kỹ năng giải quyết vấn đề tốt và biết cách hòa giải mâu thuẫn.",
                "Luôn tự tin khẳng định bản thân và truyền cảm hứng cho bạn bè xung quanh.",
                "Thể hiện sự quan tâm sâu sắc đến cộng đồng qua các hoạt động thiện nguyện.",
                "Rút ra được những bài học giá trị và vận dụng vào thực tế sau mỗi hoạt động."
            ),
            ExcelKeywords.GRADE_H to listOf(
                "Tham gia đầy đủ và tích cực vào các hoạt động trải nghiệm của trường lớp.",
                "Thực hiện tốt các nhiệm vụ cá nhân được phân công trong nhóm.",
                "Biết cách hợp tác, lắng nghe và tôn trọng ý kiến của mọi người.",
                "Thể hiện được sự tự tin cơ bản khi tham gia các hoạt động tập thể.",
                "Có ý thức bảo vệ cảnh quan môi trường và di tích tại địa phương."
            ),
            ExcelKeywords.GRADE_C to listOf(
                "Còn thụ động, chưa mạnh dạn tham gia vào các hoạt động chung.",
                "Kỹ năng làm việc nhóm còn hạn chế, hay ỷ lại vào bạn khác.",
                "Cần tích cực hơn trong việc đưa ra ý tưởng và thực hiện nhiệm vụ."
            )
        ),
        "TN-XH" to mapOf(
            ExcelKeywords.GRADE_T to listOf(
                "Ham học hỏi, tích cực khám phá thế giới tự nhiên và xã hội.",
                "Nắm vững kiến thức về môi trường sống và các hoạt động của con người.",
                "Có kỹ năng quan sát tốt và diễn đạt rõ ràng các hiện tượng xung quanh.",
                "Thực hiện tốt việc bảo vệ môi trường và giữ gìn vệ sinh cá nhân."
            ),
            ExcelKeywords.GRADE_H to listOf(
                "Nắm được các kiến thức cơ bản về gia đình, trường học và thiên nhiên.",
                "Biết cách phòng tránh tai nạn và thương tích đơn giản.",
                "Hoàn thành các bài tập và tham gia tích cực các hoạt động trên lớp.",
                "Có ý thức bảo vệ cây xanh và các con vật có ích."
            ),
            ExcelKeywords.GRADE_C to listOf(
                "Chưa ghi nhớ tốt các nội dung đã học về tự nhiên và xã hội.",
                "Còn lúng túng khi thực hiện các hoạt động quan sát thực tế.",
                "Cần tập trung hơn để nắm bắt kiến thức về thế giới xung quanh."
            )
        )
    )

    fun getSampleBank() = subjectRemarksBank
}
