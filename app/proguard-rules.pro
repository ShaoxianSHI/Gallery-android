# Release 构建的 R8 keep 规则。

# Room 生成的实现类与实体字段由反射/生成代码使用。
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep class androidx.room.** { *; }
-dontwarn androidx.room.paging.**

# 保留注解，Room / Compose / kotlinx 的元数据依赖。
-keepattributes *Annotation*, InnerClasses, Signature

# 本项目的数据库实体与 DAO。
-keep class io.github.shaoxianshi.gallery.core.data.index.** { *; }
