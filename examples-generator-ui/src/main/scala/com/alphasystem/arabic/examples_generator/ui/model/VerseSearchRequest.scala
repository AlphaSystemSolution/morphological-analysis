package com.alphasystem
package arabic
package examples_generator
package ui
package model

import arabic.utils.ScriptType

case class VerseSearchRequest(scriptType: ScriptType, chapterNumber: Int, startVerseIndex: Int, endVerseIndex: Int)
