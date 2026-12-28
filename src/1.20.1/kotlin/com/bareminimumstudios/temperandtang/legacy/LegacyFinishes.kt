package com.bareminimumstudios.temperandtang.legacy

import com.bareminimumstudios.temperandtang.smithing.Finish

// 1.20.1 has neither the mace nor wind charges.
internal val legacyFinishes = Finish.entries.filterNot { it == Finish.REBOUND_HEAD }
