package com.cpsharing;

import com.cpsharing.common.security.CaptchaService;
import com.cpsharing.common.security.SecurityUtils;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.*;

/** 图形验证码一次性与有效期测试 */
class CaptchaServiceTest {

    private final CaptchaService captchaService = new CaptchaService();

    @Test
    void captchaIsOneTimeAndCaseInsensitive() {
        MockHttpSession session = new MockHttpSession();
        assertNotNull(captchaService.generate(session).get("image"));
        String code = (String) session.getAttribute(SecurityUtils.SESSION_CAPTCHA);
        assertNotNull(code);
        assertEquals(4, code.length());

        // 大小写不敏感，第一次校验通过后立即作废
        assertTrue(captchaService.validate(session, code.toLowerCase()));
        assertFalse(captchaService.validate(session, code));
    }

    @Test
    void expiredCaptchaIsRejected() {
        MockHttpSession session = new MockHttpSession();
        captchaService.generate(session);
        String code = (String) session.getAttribute(SecurityUtils.SESSION_CAPTCHA);
        session.setAttribute(SecurityUtils.SESSION_CAPTCHA_TIME,
                System.currentTimeMillis() - (SecurityUtils.CAPTCHA_EXPIRE_MINUTES + 1) * 60_000L);
        assertFalse(captchaService.validate(session, code));
    }

    @Test
    void emptyInputIsRejected() {
        MockHttpSession session = new MockHttpSession();
        captchaService.generate(session);
        assertFalse(captchaService.validate(session, ""));
        assertFalse(captchaService.validate(null, "ABCD"));
    }
}
