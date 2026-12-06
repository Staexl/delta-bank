package com.delta.bank.ui.screens;

import com.delta.bank.model.AccountType;
import com.delta.bank.service.BankService;
import com.delta.bank.ui.AppContext;
import com.delta.bank.ui.Theme;
import com.delta.bank.ui.components.Btn;
import com.delta.bank.ui.components.Card;
import com.delta.bank.ui.components.Paragraph;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Dimension;
import java.math.BigDecimal;

/**
 * Posts a month of interest.
 *
 * <p>This is the feature the original left as a comment reading
 * {@code //add interest function please!!!! sad face XD}. It previews the run before it
 * happens, and the service refuses to post twice in the same calendar month.</p>
 */
public final class InterestScreen extends Screen {

    private static final long serialVersionUID = 1L;

    private final JLabel eligible = new JLabel();
    private final JLabel total = new JLabel();
    private final JLabel period = new JLabel();
    private final JLabel rates = new JLabel();
    private final Btn post = Btn.primary("Post interest for this month").wide();

    public InterestScreen(AppContext ctx) {
        super(ctx, "Interest", "One month of interest, credited to every eligible account.");

        post.onClick(e -> confirmAndPost());

        JLabel eligibleCaption = tileCaption("ELIGIBLE ACCOUNTS");
        eligible.setFont(Theme.NUMERIC_LARGE);
        eligible.setForeground(Theme.INK);
        eligible.setAlignmentX(LEFT_ALIGNMENT);

        JLabel totalCaption = tileCaption("TOTAL TO POST");
        total.setFont(Theme.NUMERIC_LARGE);
        total.setForeground(Theme.POSITIVE);
        total.setAlignmentX(LEFT_ALIGNMENT);

        period.setFont(Theme.SMALL);
        period.setForeground(Theme.INK_MUTED);
        period.setAlignmentX(LEFT_ALIGNMENT);

        rates.setFont(Theme.BODY);
        rates.setForeground(Theme.INK_MUTED);
        rates.setAlignmentX(LEFT_ALIGNMENT);

        Card summary = new Card();
        summary.setLayout(new BoxLayout(summary, BoxLayout.Y_AXIS));
        summary.pad(Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5);
        summary.setAlignmentX(LEFT_ALIGNMENT);
        summary.setMaximumSize(new Dimension(640, Integer.MAX_VALUE));

        summary.add(heading("This month's run"));
        summary.add(Box.createVerticalStrut(Theme.SPACE_4));
        summary.add(eligibleCaption);
        summary.add(eligible);
        summary.add(Box.createVerticalStrut(Theme.SPACE_4));
        summary.add(totalCaption);
        summary.add(total);
        summary.add(Box.createVerticalStrut(Theme.SPACE_2));
        summary.add(period);
        summary.add(Box.createVerticalStrut(Theme.SPACE_5));
        summary.add(post);

        Card explainer = new Card();
        explainer.setLayout(new BoxLayout(explainer, BoxLayout.Y_AXIS));
        explainer.pad(Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5);
        explainer.setAlignmentX(LEFT_ALIGNMENT);
        explainer.add(heading("How it is worked out"));
        explainer.add(Box.createVerticalStrut(Theme.SPACE_3));
        explainer.add(rates);
        explainer.add(Box.createVerticalStrut(Theme.SPACE_3));
        explainer.add(bullet("The annual rate is divided by twelve and applied to the current "
                + "balance, then rounded to the nearest cent using banker's rounding."));
        explainer.add(bullet("Frozen and closed accounts are skipped, as are balances so small "
                + "that a month's interest rounds to zero."));
        explainer.add(bullet("Each credit is written to the ledger, so a run can be audited "
                + "or reconciled afterwards."));
        explainer.add(bullet("A second run in the same calendar month is refused."));

        JPanel left = new JPanel(new java.awt.BorderLayout());
        left.setOpaque(false);
        left.setPreferredSize(new Dimension(440, 10));
        left.add(summary, java.awt.BorderLayout.NORTH);

        JPanel right = new JPanel(new java.awt.BorderLayout());
        right.setOpaque(false);
        right.add(explainer, java.awt.BorderLayout.NORTH);

        JPanel split = new JPanel(new java.awt.BorderLayout(Theme.SPACE_4, 0));
        split.setOpaque(false);
        split.add(left, java.awt.BorderLayout.WEST);
        split.add(right, java.awt.BorderLayout.CENTER);
        setBody(split);
    }

    @Override
    public String id() {
        return AppContext.INTEREST;
    }

    @Override
    public void onShow() {
        refresh();
    }

    private void refresh() {
        BankService.InterestRun preview = ctx.bank().previewMonthlyInterest();
        eligible.setText(Integer.toString(preview.accountsCredited()));
        total.setText(preview.totalPosted().withSymbol());
        period.setText("for " + preview.period());
        post.setEnabled(preview.accountsCredited() > 0);

        StringBuilder text = new StringBuilder("<html><body>");
        for (AccountType type : AccountType.values()) {
            String rate = type.annualInterestRate().multiply(BigDecimal.valueOf(100))
                              .stripTrailingZeros().toPlainString();
            text.append("<b>").append(type.label()).append("</b> — ")
                .append(type.earnsInterest() ? rate + "% a year" : "no interest")
                .append("<br>");
        }
        text.append("</body></html>");
        rates.setText(text.toString());
    }

    private void confirmAndPost() {
        BankService.InterestRun preview = ctx.bank().previewMonthlyInterest();
        ConfirmDialog confirm = new ConfirmDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this),
                "Post " + preview.totalPosted().withSymbol() + " of interest?",
                preview.accountsCredited() + " account"
                + (preview.accountsCredited() == 1 ? " will be" : "s will be")
                + " credited for " + preview.period()
                + ". Each credit is written to the ledger and cannot be reversed from here.",
                "Post interest");
        confirm.setVisible(true);
        if (!confirm.confirmed()) {
            return;
        }
        attempt(() -> {
            BankService.InterestRun run = ctx.bank().applyMonthlyInterest();
            banner.success("Posted " + run.totalPosted().withSymbol() + " across "
                    + run.accountsCredited() + " account"
                    + (run.accountsCredited() == 1 ? "" : "s") + " for " + run.period() + ".");
            refresh();
        });
    }

    private static JLabel tileCaption(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.SMALL_STRONG);
        label.setForeground(Theme.INK_FAINT);
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        return label;
    }

    private static JLabel bullet(String text) {
        Paragraph label = new Paragraph("&bull;&nbsp;&nbsp;" + text);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, Theme.SPACE_3, 0));
        return label;
    }
}
