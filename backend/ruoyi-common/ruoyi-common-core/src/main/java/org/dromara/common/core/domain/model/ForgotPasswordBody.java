package org.dromara.common.core.domain.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

/**
 * 忘记密码重置对象
 */
@Data
public class ForgotPasswordBody extends LoginBody {

    /**
     * 用户名
     */
    @NotBlank(message = "{user.username.not.blank}")
    @Length(min = 2, max = 30, message = "{user.username.length.valid}")
    private String username;

    /**
     * 新密码
     */
    @NotBlank(message = "{user.password.not.blank}")
    @Length(min = 5, max = 30, message = "{user.password.length.valid}")
    private String newPassword;

    /**
     * 确认新密码
     */
    @NotBlank(message = "确认密码不能为空")
    @Length(min = 5, max = 30, message = "确认密码长度必须在{min}到{max}个字符之间")
    private String confirmPassword;
    /** 绑定的手机或邮箱 */
    @NotBlank(message = "验证目标不能为空")
    private String verificationTarget;

    /** 验证渠道：sms 或 email */
    @NotBlank(message = "验证方式不能为空")
    @Pattern(regexp = "sms|email", message = "验证方式仅支持 sms 或 email")
    private String verificationType;

    /** 一次性身份验证码 */
    @NotBlank(message = "身份验证码不能为空")
    private String verificationCode;
}
