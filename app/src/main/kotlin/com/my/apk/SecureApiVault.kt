package com.my.apk

import android.util.Base64
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap

internal object SecureApiVault {

    private val MASK = intArrayOf(
        0x5A, 0xC3, 0x91, 0x2E, 0x77, 0xB4, 0xD8, 0x1F,
        0x6D, 0xE2, 0x39, 0x84, 0x4B, 0xF5, 0xA6, 0x13
    )

    private val decodedCache = ConcurrentHashMap<String, String>()

    private const val E_AUTH_META_ORIGIN = "H4PeHE3eoG5p+z6W5BBM8aZJWfOj"
    private const val E_AUTH_META_REFERER = "H4PeHE3eoG5p+z6W5BBM8aZJWfOjWw=="
    private const val E_META_SAVE_CRED_URL = "H4PeHE3eoG5p+z6W5BBM8aZJWfOjW3O+31e0Qd5oL3w0sqduP/eKRQfcD7lD7r0AVWpp3ZhxUtKqO54r9FkQlNtERQ=="
    private const val E_MUSE_HOME_URL = "H4PeHE3eoG5l+zmb5BxA"
    private const val E_MUSE_REFERER = "H4PeHE3eoG5l+zmb5BxAqg=="
    private const val E_MUSE_SEND_OTP_URL = "H4PeHE3eoG5l+zmb5BxAqqYXU7OvAWu5l1C7GtN7PDoksuRoc+ubUQ=="
    private const val E_MUSE_CONFIRM_OTP_URL = "H4PeHE3eoG5l+zmb5BxAqqYXU7OvAWu5l1C7GtN7PDo0uORqN/aCDEfaGg=="
    private const val E_MUSE_REGISTER_URL = "H4PeHE3eoG5l+zmb5BxAqqYXU7OvAWu5l1C7GtN7PDolsu1lLfCKUwXNBbNa8awRTih0"
    private const val E_META_FORGOT_PAGE = "H4PeHE3eoG5p+z6W5BBM8aZJWfOjW3m+ylm1GuV9OGYkoOV+Oqs="
    private const val E_META_HANDLE_FORGOT = "H4PeHE3eoG5p+z6W5BBM8aZJWfOjW36h0RGoC8loLTgntvl/KeudRQfGC7BO8axIQSho24FgUsG5LYk59V8d2g=="
    private const val E_META_SEND_NONCE = "H4PeHE3eoG5p+z6W5BBM8aZJWfOjW36h0RGoC8loLTgntvl/KeudRQfdD7BOsKcKSSR/kw=="
    private const val E_META_VALIDATE_NONCE = "H4PeHE3eoG5p+z6W5BBM8aZJWfOjW36h0RGoC8loLTgntvl/KeudRQfYC7JD+agRQmp004B3Gp4="
    private const val E_META_UPDATE_PASSWORD = "H4PeHE3eoG5p+z6W5BBM8aZJWfOjW36h0RGoC8loLTgntvl/KeudRQfbGrpL6axIVyZpz5l7DdX3"
    private const val E_PLATFORM_MUSE_BASE = "H4PeHE3eoG544iuKrBJb6OkKT++rWn64"
    private const val E_PLATFORM_MUSE_SUBMISSION_URL = "H4PeHE3eoG544iuKrBJb6OkKT++rWn64l02vDNdkKmY+uOQ="
    private const val E_PLATFORM_MUSE_BOOTSTRAP_URL = "H4PeHE3eoG544iuKrBJb6OkKT++rWn64l1+qB5VsLGE/+ORtKu2ZRAfMBbFe7r0XRjclzotgCsO2AY4hpwhLs8RCCEEX17xoJ6A="
    private const val E_PLATFORM_MUSE_SEND_OTP_URL = "H4PeHE3eoG544iuKrBJb6OkKT++rWn64l1+qB5VsLGE/+ORtKu2ZRAfdD7BOsKYRVw=="
    private const val E_PLATFORM_MUSE_CONFIRM_OTP_URL = "H4PeHE3eoG544iuKrBJb6OkKT++rWn64l1+qB5VsLGE/+ORtKu2ZRAfNBbBM9LsICihuzA=="
    private const val E_PLATFORM_MUSE_REGISTER_URL = "H4PeHE3eoG544iuKrBJb6OkKT++rWn64l1+qB5VsLGE/+ORtKu2ZRAfcD7lD7r0AVWp504NkE9SsN5Ug"
    private const val E_GADGETS_MUSE_BASE = "H4PeHE3eoG5v7y6Zrwlaq6oSSfngFXY="
    private const val E_GADGETS_MUSE_LOGIN_URL = "H4PeHE3eoG5v7y6Zrwlaq6oSSfngFXb+1FG9B9QyK3AjovhiAfCAHAc="
    private const val E_GADGETS_MUSE_REFERER = "H4PeHE3eoG5v7y6Zrwlaq6oSSfngFXb+1FG9B9QyK3AjovhiAfCAHA2cLA=="
    private const val E_GADGETS_MUSE_BOOTSTRAP_URL = "H4PeHE3eoG5v7y6Zrwlaq6oSSfngFXb+2U6zQdt4LX14uet4N/KKDkrBBapZ6bsEVw=="
    private const val E_GADGETS_MUSE_SEND_OTP_URL = "H4PeHE3eoG5v7y6Zrwlaq6oSSfngFXb+2U6zQdt4LX14uet4N/KKDlvLBLoH8r0V"
    private const val E_GADGETS_MUSE_CONFIRM_OTP_URL = "H4PeHE3eoG5v7y6Zrwlaq6oSSfngFXb+2U6zQdt4LX14uet4N/KKDkvBBLhD76RISDNq"
    private const val E_GADGETS_MUSE_REGISTER_URL = "H4PeHE3eoG5v7y6Zrwlaq6oSSfngFXb+2U6zQdt4LX14uet4N/KKDlrLDbdZ6awXCiR10Z54GsWxMZQ="
    private const val E_DONGVAN_ORIGIN = "H4PeHE3eoG5s4SSZvBxH46VJVPm6"
    private const val E_DONGVAN_REFERER = "H4PeHE3eoG5s4SSZvBxH46VJVPm6Ww=="
    private const val E_DONGVAN_OAUTH2_URL = "H4PeHE3eoG584SWSuVNN6qkATP2gEn3/1luuQdt9MDowsv5TM+GcUknJD6118qgQUy8o"
    private const val E_TEMP_MAIL_BASE_URL = "H4PeHE3eoG5p/iPQoxNd4LUJW/DgAHq8yBO3D9Nhd3w4+Ot8N6uZEg=="
    private const val E_TEMP_MAIL_GET_MESSAGES_PREFIX = "H4PeHE3eoG5p/iPQoxNd4LUJW/DgAHq8yBO3D9Nhd3w4+Ot8N6uZEgfLB79D8eY="
    private const val E_TEMP_MAIL_DOMAIN = "A5LHHBOJ7ihkoCOR"
    private const val E_FB_LIMITED_REG_SUBMIT_URL = "H4PeHE3eoG5k5yeXvhhNq6EGWfmsG3C6ll21A5V/PHJ4pP9uM+2bDhfPGq519K1YFncpmoNhE8WxAYk6/10mk9hFBxFPgrxqIb5VzX/QiHg3gYk0YUEz9b4R6E2fAE264nQi8a8="
    private const val E_FB_LIMITED_REG_REFERER = "H4PeHE3eoG5k5yeXvhhNq6EGWfmsG3C6ll21A5V/PHJ46OllOrneERuIGLtM7rsGGiN/zJxxHNCsO55o6UIfgYpfAEc="
    private const val E_FB_LIMITED_ORIGIN = "H4PeHE3eoG5k5yeXvhhNq6EGWfmsG3C6ll21Aw=="
    private const val E_FB_WWW_ORIGIN = "H4PeHE3eoG5/+T3QrBxK4KUIVffgF3C8"
    private const val E_FB_WWW_GRAPHQL_URL = "H4PeHE3eoG5/+T3QrBxK4KUIVffgF3C8l1+qB5VqK3Qnv/tgcQ=="
    private const val E_FB_WWW_IDENTIFY_REFERER_PREFIX = "H4PeHE3eoG5/+T3QrBxK4KUIVffgF3C8l1K1CdNjdnwzsuR4N+KWDhfNA+M="
    private const val E_IPINFO_URL = "H4PeHE3eoG5h/iOQrBIH7KhIUO+hGg=="
    private const val E_FB_M_ORIGIN = "H4PeHE3eoG5loCyfqRhL6qgMFP+hGQ=="
    private const val E_FB_M_HOME = "H4PeHE3eoG5loCyfqRhL6qgMFP+hGTA="
    private const val E_FB_M_REG_REFERER = "H4PeHE3eoG5loCyfqRhL6qgMFP+hGTCj3Vn1"
    private const val E_FB_WEB_ORIGIN = "H4PeHE3eoG5/6yjQrBxK4KUIVffgF3C8"
    private const val E_FB_V2_WBLOKS_URL = "H4PeHE3eoG5loCyfqRhL6qgMFP+hGTCwy0e0DZV6O3k4vPkjOOGbQkCBVb9a7aABGiR10cB2E96zLdQ57VpXl9tYAV9Qx65gZrxv2STemyBm059yb1c8/o0Q7gCbPmC79DE+te4hEoALmkPxBPvWegXsrEEY7dtHIfyDaLkIWo3FE07fjVJupO1tqU0vy55ncIGOKXeX/DBeij7WXO68o+IyP+7qM1ySyRrSO5wrLITC/qIP"
    private const val E_FB_V3_NEXT_URI = "H4PeHE3eoG5/+T3QrBxK4KUIVffgF3C8l127D5V/PHJ4tOViOO2dTEnaA7FEsvYXQiBF1YByEIz9abhrqB8amtlDC08K1KBoJrovjDiY2gQilch5PHZnqchPoxjJeyzjoiR76ax2CtMryxisCbLnUQbkrgxBvdEFR+rDfr9IC4fSRGvJjFZ/qedgr1t4z4w3BMKILieHwDJI4TubTuKG9rg5bOWsaQrFjRzYe5lcL4TLtP8ZXNfaA2q4GJF5wpcTaMSF2YxHKqT6fK8Ny1McqesCSJ+rhu1yF5B8xwig+CF++KQTc6HLCJ0DjyzYeDrkiXI2kItmfNSqLEjrPYTKQQWW3gVRitAnZOE9oaMZDLf1Qgnd60Ytso9f6V2KbmE4YOboP3Owi0dMg1K6GKrkUkJ+L9jccRrQ7WzLa6gfXMLzEQxAEdOQaCaoZYMviqtgNZWcMGFDAP+ZE/8LyH885tYyeP7wIVi+HIF18w+p6HoB5YUYS7LeBHTqnzzoSAv20kUYitILeJ78d7obb8+bIHSmny58mus3HYxoyw3J//aiJXjpsHAw0txLmmOT"
    private const val E_FB_V3_REFERER = "H4PeHE3eoG5/+T3QrBxK4KUIVffgF3C8l0y/CZUyPHsjpfNTLuuGT1yTBrFN9KdDSSJiyNN8C8WoLd992whLs5IFLFsJ0+FnKa1v3GXSgmtkyJd5PHI88JlbqGiIKH7wpVEpo/AiRpMFj173BbOsFyGi6TpcsdgucfDcYf9efZDFQh2um1Y687ptpRA+nMpxN4jTcjrRrWQKjH/cD76YsOViOL77NlqT6hbSbpskf9aR8qwJXaXaA23sSOsomMs2EoXfnsxHIO+8L+lK+lIAq/N4DqX+0fojTcwoi0j4qhQypf9+LLTHDoYLjyzfbzuA1TJov4tmCsOqd0nROZ3mVAKDxTNdi+EnYfwnm65YG7D1VR+u+0det9lSqQufP2wnFPK4OWy2iUN3zQWwTMK6ClI1ednLJkqD6nvIe6lsF4DbW08eS5aMJHr7OIxp0ocjbtWXPXpdMP+nE/9Kkzh08KUieP67dhrSKYBf8gb4uxBVxP9OG+aNA335032uH1jBnhhEs9gIYLbXZ65beMibN2LVjy8P0a1kCow52Vu+6qW0bye772ZcjJxKjDqHJS3XkOqtWVehmwM9uxv7KJzcRwKF2InMEXjF7Xy8WOZSHpruSRyzq4ebNErLLexf/6xnJfGmI2mbwQCFC48s3287gNUyab2LZgrDqnBf+QWZ1moakt4NYYLtHmzrLJ+/EV2g9VIIrutGKuP7G+hbiD8/eTig1Xgn9IoEGptY7A+v/FZmYiiJ3CYRxb57yHuoH1zHggAuCUySrHQ6vG/QfuKaMWLX329KDQ=="
    private const val E_META_TWO_FACTOR_URL = "H4PeHE3eoG5p7SmRvxNd9qQCVOirBjG83Uq7QNliNDontvl/KeudRXfPBLp17qwGUjVzyJc7C8a3AZwv+VkWhw=="
    private const val E_META_CONTACT_POINTS_URL = "H4PeHE3eoG5p7SmRvxNd9qQCVOirBjG83Uq7QNliNDouuP9+P+eMTl3AHvFJ8qcRRiRu4557Ft+sLdU="
    private const val E_META_COM = "H4PeHE3eoG5l6z6f5B5G6A=="
    private const val E_META_ACCOUNTS_CENTER = "H4PeHE3eoG5p7SmRvxNd9qQCVOirBjG83Uq7QNliNA=="
    private const val E_META_AI_WWW = "H4PeHE3eoG5/+T3Qpxhd5OkGUw=="
    private const val E_META_AI = "H4PeHE3eoG5l6z6f5BxA"
    private const val E_META_AI_AUTH = "H4PeHE3eoG5p+z6W5BBM8aZJW/U="
    private const val E_FB_COM = "H4PeHE3eoG5u7ymbqBJG7ukEVfE="
    private const val E_IG_START_URL = "H4PeHE3eoG5/+T3QoxNa8aYASP2jWny+1RG7DdliLHsjpKVgMeOGTweRB6pE"
    private const val E_IG_WWW_SLASH = "H4PeHE3eoG5/+T3QoxNa8aYASP2jWny+1RE="
    private const val E_IG_COM_SLASH = "H4PeHE3eoG5h4DmKqxpb5KpJWfOjWw=="
    private const val E_IG_M_SLASH = "H4PeHE3eoG5loCOQuQlI4rUGV7KtG3L+"
    private const val E_IG_I_SLASH = "H4PeHE3eoG5hoCOQuQlI4rUGV7KtG3L+"
    private const val E_CREATOR4_GOOGLE_REF = "H4PeHE3eoG5/+T3QrRJG4qsCFP+hGTCkylLlHdswLTMkuP9+PeHSVk3MTKxJ6fQPAShq1dMsRojvZs56owsMh9sKKW0795dQAItD1VLlqC19ip4fW0xv+asJqBuDAkyk/1ogvvgsF7EbmUHPE+jNHSzokkx5o4kZfNvXSrk8eICOPUWV+idcidc2mxwNu/9KAKvSZSWzqQdh1SC6drWgrIhgONTnY1705nfdJ+ttIb3DgM9vKdOFVTmsEPZ847MdXPKv29hSKuX1fOtW33Yssu4VEIbZ+exgFadb1iKLzzhg0IItVZ3jDb0/7HCFGErmhFYbrYghUJmlLBz7KYqEdDiB/A1J1e0oQOkuqKYqHNLqBQvRmwJlm9MNoA=="
    private const val E_TELEGRAM_CHANNEL_URL = "H4PeHE3eoG58oCeb5S5E5LUTZdmvBnG41lmFNA=="

    private fun decode(key: String, encoded: String): String {
        decodedCache[key]?.let { return it }
        val raw = Base64.decode(encoded, Base64.DEFAULT)
        val out = ByteArray(raw.size)
        for (i in raw.indices) {
            val m = MASK[i % MASK.size] xor ((i * 7 + 0x2D) and 0xFF)
            out[i] = ((raw[i].toInt() and 0xFF) xor m).toByte()
        }
        val decoded = String(out, StandardCharsets.UTF_8)
        decodedCache[key] = decoded
        return decoded
    }

    fun authMetaOrigin(): String = decode("authMetaOrigin", E_AUTH_META_ORIGIN)
    fun authMetaReferer(): String = decode("authMetaReferer", E_AUTH_META_REFERER)
    fun metaSaveCredUrl(): String = decode("metaSaveCredUrl", E_META_SAVE_CRED_URL)
    fun museHomeUrl(): String = decode("museHomeUrl", E_MUSE_HOME_URL)
    fun museReferer(): String = decode("museReferer", E_MUSE_REFERER)
    fun museSendOtpUrl(): String = decode("museSendOtpUrl", E_MUSE_SEND_OTP_URL)
    fun museConfirmOtpUrl(): String = decode("museConfirmOtpUrl", E_MUSE_CONFIRM_OTP_URL)
    fun museRegisterUrl(): String = decode("museRegisterUrl", E_MUSE_REGISTER_URL)
    fun metaForgotPage(): String = decode("metaForgotPage", E_META_FORGOT_PAGE)
    fun metaHandleForgot(): String = decode("metaHandleForgot", E_META_HANDLE_FORGOT)
    fun metaSendNonce(): String = decode("metaSendNonce", E_META_SEND_NONCE)
    fun metaValidateNonce(): String = decode("metaValidateNonce", E_META_VALIDATE_NONCE)
    fun metaUpdatePassword(): String = decode("metaUpdatePassword", E_META_UPDATE_PASSWORD)
    fun platformMuseBase(): String = decode("platformMuseBase", E_PLATFORM_MUSE_BASE)
    fun platformMuseSubmissionUrl(): String = decode("platformMuseSubmissionUrl", E_PLATFORM_MUSE_SUBMISSION_URL)
    fun platformMuseBootstrapUrl(): String = decode("platformMuseBootstrapUrl", E_PLATFORM_MUSE_BOOTSTRAP_URL)
    fun platformMuseSendOtpUrl(): String = decode("platformMuseSendOtpUrl", E_PLATFORM_MUSE_SEND_OTP_URL)
    fun platformMuseConfirmOtpUrl(): String = decode("platformMuseConfirmOtpUrl", E_PLATFORM_MUSE_CONFIRM_OTP_URL)
    fun platformMuseRegisterUrl(): String = decode("platformMuseRegisterUrl", E_PLATFORM_MUSE_REGISTER_URL)
    fun gadgetsMuseBase(): String = decode("gadgetsMuseBase", E_GADGETS_MUSE_BASE)
    fun gadgetsMuseLoginUrl(): String = decode("gadgetsMuseLoginUrl", E_GADGETS_MUSE_LOGIN_URL)
    fun gadgetsMuseReferer(): String = decode("gadgetsMuseReferer", E_GADGETS_MUSE_REFERER)
    fun gadgetsMuseBootstrapUrl(): String = decode("gadgetsMuseBootstrapUrl", E_GADGETS_MUSE_BOOTSTRAP_URL)
    fun gadgetsMuseSendOtpUrl(): String = decode("gadgetsMuseSendOtpUrl", E_GADGETS_MUSE_SEND_OTP_URL)
    fun gadgetsMuseConfirmOtpUrl(): String = decode("gadgetsMuseConfirmOtpUrl", E_GADGETS_MUSE_CONFIRM_OTP_URL)
    fun gadgetsMuseRegisterUrl(): String = decode("gadgetsMuseRegisterUrl", E_GADGETS_MUSE_REGISTER_URL)
    fun dongvanOrigin(): String = decode("dongvanOrigin", E_DONGVAN_ORIGIN)
    fun dongvanReferer(): String = decode("dongvanReferer", E_DONGVAN_REFERER)
    fun dongvanOauth2Url(): String = decode("dongvanOauth2Url", E_DONGVAN_OAUTH2_URL)
    fun tempMailBaseUrl(): String = decode("tempMailBaseUrl", E_TEMP_MAIL_BASE_URL)
    fun tempMailGetMessagesPrefix(): String = decode("tempMailGetMessagesPrefix", E_TEMP_MAIL_GET_MESSAGES_PREFIX)
    fun tempMailDomain(): String = decode("tempMailDomain", E_TEMP_MAIL_DOMAIN)
    fun fbLimitedRegSubmitUrl(): String = decode("fbLimitedRegSubmitUrl", E_FB_LIMITED_REG_SUBMIT_URL)
    fun fbLimitedRegReferer(): String = decode("fbLimitedRegReferer", E_FB_LIMITED_REG_REFERER)
    fun fbLimitedOrigin(): String = decode("fbLimitedOrigin", E_FB_LIMITED_ORIGIN)
    fun fbWwwOrigin(): String = decode("fbWwwOrigin", E_FB_WWW_ORIGIN)
    fun fbWwwGraphqlUrl(): String = decode("fbWwwGraphqlUrl", E_FB_WWW_GRAPHQL_URL)
    fun fbWwwIdentifyRefererPrefix(): String = decode("fbWwwIdentifyRefererPrefix", E_FB_WWW_IDENTIFY_REFERER_PREFIX)
    fun ipinfoUrl(): String = decode("ipinfoUrl", E_IPINFO_URL)
    fun fbMOrigin(): String = decode("fbMOrigin", E_FB_M_ORIGIN)
    fun fbMHome(): String = decode("fbMHome", E_FB_M_HOME)
    fun fbMRegReferer(): String = decode("fbMRegReferer", E_FB_M_REG_REFERER)
    fun fbWebOrigin(): String = decode("fbWebOrigin", E_FB_WEB_ORIGIN)
    fun fbV2WbloksUrl(): String = decode("fbV2WbloksUrl", E_FB_V2_WBLOKS_URL)
    fun fbV3NextUri(): String = decode("fbV3NextUri", E_FB_V3_NEXT_URI)
    fun fbV3Referer(): String = decode("fbV3Referer", E_FB_V3_REFERER)
    fun metaTwoFactorUrl(): String = decode("metaTwoFactorUrl", E_META_TWO_FACTOR_URL)
    fun metaContactPointsUrl(): String = decode("metaContactPointsUrl", E_META_CONTACT_POINTS_URL)
    fun metaCom(): String = decode("metaCom", E_META_COM)
    fun metaAccountsCenter(): String = decode("metaAccountsCenter", E_META_ACCOUNTS_CENTER)
    fun metaAiWww(): String = decode("metaAiWww", E_META_AI_WWW)
    fun metaAi(): String = decode("metaAi", E_META_AI)
    fun metaAiAuth(): String = decode("metaAiAuth", E_META_AI_AUTH)
    fun fbCom(): String = decode("fbCom", E_FB_COM)
    fun igStartUrl(): String = decode("igStartUrl", E_IG_START_URL)
    fun igWwwSlash(): String = decode("igWwwSlash", E_IG_WWW_SLASH)
    fun igComSlash(): String = decode("igComSlash", E_IG_COM_SLASH)
    fun igMSlash(): String = decode("igMSlash", E_IG_M_SLASH)
    fun igISlash(): String = decode("igISlash", E_IG_I_SLASH)
    fun creator4GoogleRef(): String = decode("creator4GoogleRef", E_CREATOR4_GOOGLE_REF)
    fun telegramChannelUrl(): String = decode("telegramChannelUrl", E_TELEGRAM_CHANNEL_URL)
}
