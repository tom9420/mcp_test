package com.gameapi.user.model.dto;

import com.gameapi.user.enums.BindRequiredLevel;
import lombok.Builder;
import lombok.Getter;

/** 登录后弹窗判断结果。 */
@Getter
@Builder
public class PostLoginCheckResultDTO {

    /** 是否弹出 KYC。第一批固定 false。 */
    private final boolean kycPopup;

    /** KYC 地址。第一批固定空串。 */
    private final String kycUrl;

    /** 是否展示绑手机弹窗。 */
    private final boolean bindPhonePrompt;

    /** 绑手机弹窗强度。 */
    private final BindRequiredLevel bindRequiredLevel;
}
