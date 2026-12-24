package dev.jombi.birthminder

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.datetime.date

object Birth : Table() {
    val id = integer("id").autoIncrement()
    val birthDate = date("birth_date").index()
    val userId = long("user_id").uniqueIndex()

    override val primaryKey = PrimaryKey(id)
}
