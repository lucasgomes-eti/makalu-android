package eti.lucasgomes.makalu.shared

const val IMAGE_TEMP_FILE_SUFFIX = ".jpg"
const val FILE_PROVIDER_AUTHORITY = "eti.lucasgomes.makalu.provider"
private const val EMAIL_LOCAL_PART = "[A-Za-z0-9_%+-]+(\\.[A-Za-z0-9_%+-]+)*"
private const val EMAIL_DOMAIN_LABEL = "[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?"
val REGEX_EMAIL =
    "^$EMAIL_LOCAL_PART@$EMAIL_DOMAIN_LABEL(\\.$EMAIL_DOMAIN_LABEL)*\\.[A-Za-z]{2,}$".toRegex()
val REGEX_PASSWORD = "^(?=.*[A-Za-z])(?=.*\\d).+$".toRegex()

const val MAX_PASSWORD_LENGTH = 25

const val MIN_PASSWORD_LENGTH = 8

const val PROFILE_PIC_TEMP_FILE_PREFIX = "profile_pic_"
