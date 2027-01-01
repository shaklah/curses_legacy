bool isCurseColor(vec3 source) {
    ivec3 rgb = ivec3(round(source * 255.0));
    int hex = (rgb.r << 16) | (rgb.g << 8) | rgb.b;
    switch (hex) {
        case 0xFFE7EC:
        case 0xFFF1F6:
        case 0xFFFBFF:
        case 0xFFFFFF:
        case 0xFF9CA6:
        case 0xFF4C5C:
        case 0xFF4E60:
        case 0xFF5166:
        case 0xFF5971:
        case 0xFF617D:
        case 0xCE1800:
        case 0xEC1B00:
        case 0xFF1C00:
        case 0xFF2201:
        case 0xFF2903:
        case 0xBF0006:
        case 0xD71900:
        case 0xFE020A:
        case 0xFF060F:
        case 0xFF0B15:
        case 0x7F0F00:
        case 0x951503:
        case 0xAD1905:
        case 0xCD220B:
        case 0xEE2A0F:
        case 0x2C0500:
        case 0x4E0600:
        case 0x6C0900:
        case 0x910D00:
        case 0xBE1200:
            return true;
        default:
            return false;
    }
}
