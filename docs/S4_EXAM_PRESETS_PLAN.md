# S4: plan for the exam presets (photo and signature size rules). Research not started.

Written 2026-12-04 by the lead. **No number in this plan is a fact.** Every number in the app will come from an official notice, with proof, and you approve a short list.

## 1. What gets researched
For each exam on the short list, the rule for the two images candidates upload:
- **photo:** file type, size range in KB, width x height (pixels or cm), background colour if stated;
- **signature:** the same;
- where an exam also asks for a thumb impression or a document PDF, its size limit.
Nothing else (fees, dates, eligibility) is collected.

## 2. Which exams (the short list)
1. I propose 8 to 12 national exams that Indian students and teachers commonly apply to (for example UPSC, SSC, IBPS and SBI bank exams, railway exams, NEET, JEE Main, CUET, GATE, CTET). I take the names from official exam bodies' own lists, not from a blog.
2. You cross out the ones you do not want and add any you need. **The list is yours.** I never add an exam the app has no reason to carry.

## 3. How each number is collected
For every number I write one row in `docs/exam_presets/EVIDENCE.csv`:
`exam | field | value | official page URL | date I read it | exact quote (word for word) | page or section | cycle (e.g. 2026-27)`
Rules:
- **Only official pages count:** the exam body's own site or its notification PDF (government domains such as `.gov.in`, `.nic.in`, or the exam body's own domain). A coaching site, a news site or a forum is never a source.
- **Current cycle only.** If the notice for the current cycle is not out, the row says "not published yet" and the exam gets no preset. I do not carry last year's number forward.
- **Exact quote.** If the notice gives centimetres and the app needs pixels, both the quote and my conversion are written, and the conversion rule is stated (I do not round silently).
- **Read twice.** Each number is read once from the web page text and once from the PDF or a fresh fetch. If the two differ, the row is marked "conflict" and the exam is held back.
- **ExamMint (or any aggregator) is a cross-check only.** I compare after the official row exists. A difference is reported to you as a difference; the official notice wins; the aggregator is never quoted as a source.
- **If a page cannot be opened or read** (blocked, scanned image, wrong language I cannot read reliably), the row says so and no number is entered.

## 4. What you see
One page, `EXAM_PRESETS_PROPOSAL.html`, about 10 minutes to read:
- a table, one row per exam: photo rule, signature rule, a link to the official page, the date I read it;
- a column for anything that disagreed with the cross-check;
- one tick box per exam: **Approve / Drop**.
**Nothing goes into the app until you have ticked Approve.** The builder is given only approved rows, and each preset in the code carries its source link, cycle and the date it was checked.

## 5. After approval
- Presets expire. Each carries `valid_for` (the cycle) and `checked_on`. The app can show the exam name and cycle on the preset so a candidate knows which year it is for. How and when to refresh each year is a decision for you later (M3 or M7); I will not decide it silently.
- The app never tells a candidate "this will be accepted". It only says "this fits the size in the official notice for <cycle>, read the notice before you apply" (wording to be written with you at M3).

## 6. When
- Research runs **before M3**, in parallel with M1 and M2, so M3 is never blocked. M0 is first. Nothing starts until you have answered the questions in the S4 report.
- Cost: web research by me only. No builder, no Flash sessions.

## 7. What you decide
1. The short list (cross out / add).
2. For each exam: Approve or Drop.
3. Who refreshes presets next year (later).
