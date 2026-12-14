package android.net

import android.net.Uri
import android.os.Parcel
import android.os.Parcelable

/**
 * JVM 单测里的 Uri 占位实现。android.jar 的 Uri.parse 在纯 JVM 测试中被替换成返回 null，
 * 而 ScannedPhoto.uri 是非空类型，因此这里直接实现一个最小 Uri。
 * 排序/过滤逻辑不读取 Uri 内容，只把它当作身份标识。
 */
class TestUri(private val value: String) : Uri() {
    override fun buildUpon(): Uri.Builder = throw UnsupportedOperationException()
    override fun getAuthority(): String? = null
    override fun getEncodedAuthority(): String? = null
    override fun getEncodedFragment(): String? = null
    override fun getEncodedPath(): String? = null
    override fun getEncodedQuery(): String? = null
    override fun getEncodedSchemeSpecificPart(): String = value
    override fun getEncodedUserInfo(): String? = null
    override fun getFragment(): String? = null
    override fun getHost(): String? = null
    override fun getLastPathSegment(): String? = value
    override fun getPath(): String? = value
    override fun getPathSegments(): List<String> = listOf(value)
    override fun getPort(): Int = -1
    override fun getQuery(): String? = null
    override fun getScheme(): String? = "content"
    override fun getSchemeSpecificPart(): String = value
    override fun getUserInfo(): String? = null
    override fun isHierarchical(): Boolean = true
    override fun isRelative(): Boolean = false
    override fun describeContents(): Int = 0
    override fun writeToParcel(dest: Parcel, flags: Int) = Unit
    override fun compareTo(other: Uri): Int = value.compareTo(other.toString())
    override fun toString(): String = value

    companion object CREATOR : Parcelable.Creator<TestUri> {
        override fun createFromParcel(source: Parcel): TestUri = TestUri("")
        override fun newArray(size: Int): Array<TestUri?> = arrayOfNulls(size)
    }
}
