package app.moodlog.data

/**
 * A three-level feelings wheel: 7 core emotions, 41 more specific ones, and 82 at the outer edge.
 * [id] is the full path ("Fearful/Scared/Helpless") and is what gets stored on an entry.
 */
class Emotion(
    val name: String,
    val description: String,
    val level: Int,
    val parent: Emotion?,
    val colorArgb: Long,
) {
    val children = mutableListOf<Emotion>()
    val id: String get() = path.joinToString("/") { it.name }
    val path: List<Emotion> get() = (parent?.path ?: emptyList()) + this
    val core: Emotion get() = parent?.core ?: this
}

object Emotions {
    val core: List<Emotion>
    private val byId: Map<String, Emotion>

    fun find(id: String): Emotion? = byId[id]

    val all: List<Emotion> get() = byId.values.toList()

    private class Builder(private val parent: Emotion) {
        fun e(name: String, description: String, block: Builder.() -> Unit = {}) {
            val em = Emotion(name, description, parent.level + 1, parent, parent.colorArgb)
            parent.children += em
            Builder(em).block()
        }
    }

    private fun root(list: MutableList<Emotion>, name: String, color: Long, description: String, block: Builder.() -> Unit) {
        val em = Emotion(name, description, 0, null, color)
        list += em
        Builder(em).block()
    }

    init {
        val roots = mutableListOf<Emotion>()

        root(roots, "Happy", 0xFFF2D479, "A broad sense of wellbeing, pleasure or satisfaction.") {
            e("Playful", "Lighthearted and up for fun, not taking things too seriously.") {
                e("Aroused", "Stirred up and energised, physically or emotionally alert and eager.")
                e("Cheeky", "Mischievous and teasing in a good-natured, slightly bold way.")
            }
            e("Content", "Quietly satisfied with how things are, wanting nothing more right now.") {
                e("Free", "Unburdened and unrestricted, able to act and be as you choose.")
                e("Joyful", "Full of bright, uplifting happiness that is hard to hide.")
            }
            e("Interested", "Your attention is drawn in and you want to know or do more.") {
                e("Curious", "Eager to explore, learn or understand something new.")
                e("Inquisitive", "Actively asking questions and digging into the details.")
            }
            e("Proud", "Pleased about something you, or someone close to you, achieved.") {
                e("Successful", "You reached a goal or got the result you worked for.")
                e("Confident", "Trusting your own abilities and judgement.")
            }
            e("Accepted", "Feeling included and welcomed as you are.") {
                e("Respected", "Others treat your views, time and boundaries as important.")
                e("Valued", "You feel appreciated and that you matter to others.")
            }
            e("Powerful", "Capable and in control, able to make things happen.") {
                e("Courageous", "Ready to face fear, risk or difficulty anyway.")
                e("Creative", "Full of ideas and the urge to make or express something.")
            }
            e("Peaceful", "Calm and settled, without inner conflict or tension.") {
                e("Loving", "Warmth and deep care toward someone or something.")
                e("Thankful", "Grateful for what you have or for what someone did.")
            }
            e("Trusting", "Comfortable relying on others and letting your guard down.") {
                e("Sensitive", "Open and attuned to your own and others' feelings.")
                e("Intimate", "A close, personal connection where you feel truly known.")
            }
            e("Optimistic", "Expecting good things and seeing the positive side.") {
                e("Hopeful", "Believing something you want can still happen.")
                e("Inspired", "Moved and motivated to act, create or grow.")
            }
        }

        root(roots, "Surprised", 0xFFB7A6F7, "A reaction to something unexpected, pleasant or not.") {
            e("Startled", "A sudden jolt from something you didn't see coming.") {
                e("Shocked", "Stunned by something unexpected, often upsetting.")
                e("Dismayed", "Distressed and disheartened by an unwelcome surprise.")
            }
            e("Confused", "Unsure what is happening or what to make of it.") {
                e("Disillusioned", "Let down after discovering something isn't what you believed.")
                e("Perplexed", "Puzzled by something that doesn't add up.")
            }
            e("Amazed", "Greatly impressed by something remarkable.") {
                e("Astonished", "So surprised you can hardly believe it.")
                e("Awe", "Wonder at something vast, beautiful or powerful.")
            }
            e("Excited", "Energised anticipation about something good.") {
                e("Eager", "Keen and impatient for something to happen.")
                e("Energetic", "Full of drive and physical or mental energy.")
            }
        }

        root(roots, "Bad", 0xFF8FCFBE, "A general sense that something is off, draining or not right.") {
            e("Bored", "Uninterested and restless, nothing is engaging you.") {
                e("Indifferent", "Not caring much either way about what happens.")
                e("Apathetic", "A flat lack of motivation, interest or concern.")
            }
            e("Busy", "Occupied with lots to do and little time to spare.") {
                e("Pressured", "Pushed by demands or expectations to perform.")
                e("Rushed", "Hurrying, without enough time to do things properly.")
            }
            e("Stressed", "Strained by demands that feel bigger than your resources.") {
                e("Overwhelmed", "Too much at once, more than you can handle right now.")
                e("Out of control", "Unable to steer what is happening around or within you.")
            }
            e("Tired", "Low on energy, physically or mentally worn out.") {
                e("Sleepy", "Drowsy and ready for rest.")
                e("Unfocused", "Your attention keeps drifting and you can't concentrate.")
            }
        }

        root(roots, "Fearful", 0xFFF2A772, "A sense of threat or danger, real or imagined.") {
            e("Scared", "Afraid of something specific happening.") {
                e("Helpless", "Unable to protect yourself or change the situation.")
                e("Frightened", "Suddenly and intensely afraid.")
            }
            e("Anxious", "Uneasy worry about what might happen.") {
                e("Overwhelmed", "Worries are piling up faster than you can process them.")
                e("Worried", "Your mind keeps returning to possible problems.")
            }
            e("Insecure", "Doubting yourself or your place with others.") {
                e("Inadequate", "Feeling you aren't good enough for what is asked of you.")
                e("Inferior", "Seeing yourself as less than others.")
            }
            e("Weak", "Lacking the strength or power to cope.") {
                e("Worthless", "Feeling you have no value or nothing to offer.")
                e("Insignificant", "Feeling small, unimportant or unnoticed.")
            }
            e("Rejected", "Pushed away or not wanted by others.") {
                e("Excluded", "Deliberately left out of a group or activity.")
                e("Persecuted", "Feeling targeted or picked on unfairly.")
            }
            e("Threatened", "Sensing that someone or something could harm you.") {
                e("Nervous", "Jittery and on edge about what is coming.")
                e("Exposed", "Vulnerable and seen in a way you didn't choose.")
            }
        }

        root(roots, "Angry", 0xFFEF8181, "A strong reaction to being wronged, blocked or threatened.") {
            e("Let down", "Someone failed to do what you counted on.") {
                e("Betrayed", "Someone you trusted broke that trust.")
                e("Resentful", "Lingering bitterness about being treated unfairly.")
            }
            e("Humiliated", "Made to feel foolish or lowered in front of others.") {
                e("Disrespected", "Treated as if you, your time or your views don't matter.")
                e("Ridiculed", "Mocked or made fun of.")
            }
            e("Bitter", "Lasting anger mixed with disappointment.") {
                e("Indignant", "Angry at something you see as unjust.")
                e("Violated", "Your boundaries, rights or privacy were crossed.")
            }
            e("Mad", "Plain, strong anger.") {
                e("Furious", "Intense, hard to contain anger.")
                e("Jealous", "Angry or threatened that someone has, or may take, what you want.")
            }
            e("Aggressive", "Ready to confront, push back or attack.") {
                e("Provoked", "Deliberately goaded into a reaction.")
                e("Hostile", "Unfriendly and opposed, wanting to fight.")
            }
            e("Frustrated", "Blocked from what you are trying to do.") {
                e("Infuriated", "Frustration that has boiled over into rage.")
                e("Annoyed", "Mildly irritated by something bothersome.")
            }
            e("Distant", "Pulling back emotionally from others.") {
                e("Withdrawn", "Retreating into yourself and avoiding contact.")
                e("Numb", "Shut down, feeling little or nothing.")
            }
            e("Critical", "Focused on faults and what is wrong.") {
                e("Skeptical", "Doubting whether something is true or will work.")
                e("Dismissive", "Treating something as not worth your attention.")
            }
        }

        root(roots, "Disgusted", 0xFFA9C97A, "A strong aversion to something offensive or unpleasant.") {
            e("Disapproving", "Judging something as wrong or unacceptable.") {
                e("Judgmental", "Quick to form harsh opinions of others.")
                e("Embarrassed", "Uncomfortable on someone else's behalf, or at being associated with them.")
            }
            e("Disappointed", "Something fell short in a way that feels distasteful.") {
                e("Appalled", "Shocked and disgusted by something awful.")
                e("Revolted", "A strong sense of repulsion.")
            }
            e("Awful", "Something feels deeply unpleasant or wrong.") {
                e("Nauseated", "Sickened, sometimes physically.")
                e("Detestable", "Feeling hatred or loathing toward something, or yourself.")
            }
            e("Repelled", "Wanting to pull away from something.") {
                e("Horrified", "Filled with shock and fear at something terrible.")
                e("Hesitant", "Holding back because something feels off.")
            }
        }

        root(roots, "Sad", 0xFF86AEEF, "A sense of loss, disappointment or low mood.") {
            e("Lonely", "Wanting connection that you don't have right now.") {
                e("Isolated", "Cut off from others.")
                e("Abandoned", "Left behind by someone you relied on.")
            }
            e("Vulnerable", "Open to being hurt.") {
                e("Victimized", "Wronged or harmed by someone else.")
                e("Fragile", "Easily broken, close to your limit.")
            }
            e("Despair", "A loss of hope that things will improve.") {
                e("Grief", "Deep sorrow, often over a loss.")
                e("Powerless", "Unable to influence what is happening.")
            }
            e("Guilty", "Believing you did something wrong.") {
                e("Ashamed", "Feeling that you yourself are bad or flawed.")
                e("Remorseful", "Regret and wanting to make amends.")
            }
            e("Depressed", "A heavy, lasting low mood.") {
                e("Inferior", "Feeling less worthy or capable than others.")
                e("Empty", "Hollow, as if something is missing inside.")
            }
            e("Hurt", "Emotionally wounded by something said or done.") {
                e("Embarrassed", "Self-conscious and exposed after something awkward.")
                e("Disappointed", "Sad that something didn't turn out as you hoped.")
            }
        }

        core = roots
        val map = LinkedHashMap<String, Emotion>()
        fun walk(e: Emotion) { map[e.id] = e; e.children.forEach(::walk) }
        roots.forEach(::walk)
        byId = map
    }
}
