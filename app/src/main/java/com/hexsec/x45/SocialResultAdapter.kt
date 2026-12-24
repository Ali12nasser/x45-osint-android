package com.hexsec.x45

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.hexsec.x45.OsintEngine.CheckStatus
import com.hexsec.x45.OsintEngine.SocialResult
import com.hexsec.x45.databinding.ItemSocialResultBinding

class SocialResultAdapter(
    private val onCopyUrl: (SocialResult) -> Unit,
    private val onOpenUrl: (SocialResult) -> Unit
) : RecyclerView.Adapter<SocialResultAdapter.VH>() {

    private val items = mutableListOf<SocialResult>()

    fun submitList(newItems: List<SocialResult>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemSocialResultBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    inner class VH(private val b: ItemSocialResultBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: SocialResult) {
            val ctx = b.root.context
            b.tvPlatform.text = item.platform
            b.tvReason.text = item.reason
            b.tvUrl.text = item.url

            val (colorRes, bgRes, label) = when (item.status) {
                CheckStatus.FOUND -> Triple(
                    R.color.status_found,
                    R.color.status_found_bg,
                    AppLang.t("FOUND", "موجود")
                )
                CheckStatus.UNCERTAIN -> Triple(
                    R.color.status_uncertain,
                    R.color.status_uncertain_bg,
                    AppLang.t("UNCERTAIN", "غير مؤكد")
                )
                CheckStatus.NOT_FOUND -> Triple(
                    R.color.status_not_found,
                    R.color.status_not_found_bg,
                    AppLang.t("NOT FOUND", "غير موجود")
                )
                CheckStatus.ERROR -> Triple(
                    R.color.status_error,
                    R.color.status_error_bg,
                    AppLang.t("ERROR", "خطأ")
                )
            }

            val fg = ContextCompat.getColor(ctx, colorRes)
            val bg = ContextCompat.getColor(ctx, bgRes)
            b.statusBar.setBackgroundColor(fg)
            b.tvStatusBadge.text = label
            b.tvStatusBadge.setTextColor(fg)
            b.tvStatusBadge.setBackgroundColor(bg)

            b.btnItemCopy.setOnClickListener { onCopyUrl(item) }
            b.btnItemOpen.setOnClickListener { onOpenUrl(item) }
            b.root.setOnClickListener { onOpenUrl(item) }
        }
    }
}
