<t:page title="terms.title">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="row justify-content-center py-3 py-md-4">
        <article class="col-12 col-lg-9 sb-card sb-card-body">
            <c:choose>
                <c:when test="${lang == 'bn'}">
                    <h1 class="h2">ব্যবহারের শর্তাবলি</h1>
                    <p class="text-muted small">সর্বশেষ হালনাগাদ: ৫ ডিসেম্বর ২০২৬</p>
                    <p>শেষবাজার ব্যবহার করলে আপনি এই শর্তগুলো মেনে নিচ্ছেন।</p>
                    <h2 class="h5 mt-4">১. শেষবাজার কী</h2>
                    <p>শেষবাজার একটি মার্কেটপ্লেস, যেখানে দোকানগুলো মেয়াদ ঘনিয়ে আসা পণ্য বিক্রি করে আর ক্রেতারা তা রিজার্ভ করে দোকান থেকে তুলে নেন। বিক্রয়চুক্তি হয় ক্রেতা ও দোকানের মধ্যে; শেষবাজার সংযোগ ঘটায়।</p>
                    <h2 class="h5 mt-4">২. অ্যাকাউন্ট</h2>
                    <p>সঠিক তথ্য দিন এবং পাসওয়ার্ড গোপন রাখুন। অপব্যবহার, ভুয়া অর্ডার বা নিয়মভঙ্গ হলে অ্যাকাউন্ট সীমিত বা বন্ধ করা হতে পারে।</p>
                    <h2 class="h5 mt-4">৩. অর্ডার, পেমেন্ট ও বাতিল</h2>
                    <ul>
                        <li>রিজার্ভ করা পণ্য ${holdMinutes} মিনিট রাখা হয়; এর মধ্যে নিশ্চিত না করলে বাতিল হয়।</li>
                        <li>পেমেন্ট হয় পিকআপের সময় দোকানে নগদে।</li>
                        <li>পিকআপের সময় শুরুর আগ পর্যন্ত বিনা খরচে বাতিল করা যায়।</li>
                        <li>নিশ্চিত অর্ডার নিতে না এলে তা নো-শো; ${noShowLimit} বার নো-শো হলে অর্ডার দেওয়া বন্ধ হতে পারে।</li>
                    </ul>
                    <h2 class="h5 mt-4">৪. খাবার নিরাপত্তা</h2>
                    <p>দোকান নিশ্চিত করবে যে খাবার নিরাপদ, সঠিকভাবে সংরক্ষিত ও সঠিক মেয়াদসহ বর্ণিত। ক্রেতা নিজের অ্যালার্জি ও খাদ্যাভ্যাস বিবেচনা করে খাবার নেবেন; রেসকিউ বক্সের ভেতরের পণ্য বদলাতে পারে। কোনো সমস্যা হলে সঙ্গে সঙ্গে ডিল পেজ থেকে রিপোর্ট করুন।</p>
                    <h2 class="h5 mt-4">৫. বিক্রেতাদের জন্য</h2>
                    <p>অ্যাডমিন অনুমোদনের পরই ডিল দেওয়া যায়। সম্পন্ন অর্ডারে ${commission}% কমিশন প্রযোজ্য, যা মাস শেষে শেষবাজারকে দিতে হয়। ভুল তথ্য, অনিরাপদ খাবার বা বকেয়া কমিশনের কারণে দোকান স্থগিত হতে পারে।</p>
                    <p>আমন্ত্রণ লিংক দিয়ে আনা নতুন দোকান অনুমোদন পেয়ে প্রথম অর্ডার হস্তান্তর করলে দুই দোকানই আগামী মাস থেকে এক মাস কমিশন ছাড়া বিক্রি করে। ভুয়া অ্যাকাউন্ট বা সাজানো অর্ডারে পাওয়া পুরস্কার বাতিল করা হতে পারে।</p>
                    <h2 class="h5 mt-4">৬. রিভিউ</h2>
                    <p>শুধু সংগ্রহ করা অর্ডারে রিভিউ দেওয়া যায়। অপমানজনক বা বিভ্রান্তিকর রিভিউ সরানো হতে পারে।</p>
                    <h2 class="h5 mt-4">৭. দায়ের সীমা</h2>
                    <p>শেষবাজার যতটা সম্ভব নির্ভরযোগ্যভাবে সেবা চালায়, তবে দোকানের পণ্যের মান ও সাইট সবসময় বিরতিহীন চলবে, এমন নিশ্চয়তা দেয় না।</p>
                    <h2 class="h5 mt-4">৮. পরিবর্তন ও যোগাযোগ</h2>
                    <p>শর্তাবলি সময়ে সময়ে হালনাগাদ হতে পারে; বড় পরিবর্তন সাইটে জানানো হবে। প্রশ্ন থাকলে <a href="${ctx}/help">সাহায্য পেজ</a> দেখুন। আপনার তথ্য কীভাবে রাখা হয় তা <a href="${ctx}/privacy">গোপনীয়তা নীতি</a>তে আছে।</p>
                </c:when>
                <c:otherwise>
                    <h1 class="h2">Terms of use</h1>
                    <p class="text-muted small">Last updated: 5 December 2026</p>
                    <p>By using SheshBazar you agree to these terms.</p>
                    <h2 class="h5 mt-4">1. What SheshBazar is</h2>
                    <p>SheshBazar is a marketplace where shops sell items that are close to their expiry date and customers reserve them and collect them at the shop. The sale is between the customer and the shop; SheshBazar connects them.</p>
                    <h2 class="h5 mt-4">2. Accounts</h2>
                    <p>Give correct details and keep your password private. Misuse, fake orders or breaking these rules can lead to an account being limited or closed.</p>
                    <h2 class="h5 mt-4">3. Orders, payment and cancellation</h2>
                    <ul>
                        <li>Reserved items are held for ${holdMinutes} minutes; an order not confirmed in that time is released.</li>
                        <li>You pay the shop in cash when you collect.</li>
                        <li>You can cancel free of charge until the pickup time starts.</li>
                        <li>A confirmed order that is not collected is a no-show; after ${noShowLimit} no-shows ordering may be paused.</li>
                    </ul>
                    <h2 class="h5 mt-4">4. Food safety</h2>
                    <p>The shop makes sure the food is safe, stored properly and described with its correct expiry. Customers take their own allergies and diets into account; the contents of a Rescue Box can vary. Report any problem right away from the deal page.</p>
                    <h2 class="h5 mt-4">5. For sellers</h2>
                    <p>Deals can be listed once the admin approves the shop. A commission of ${commission}% applies to completed orders and is paid to SheshBazar at the end of each month. Wrong information, unsafe food or unpaid commission can lead to a shop being suspended.</p>
                    <p>When a new shop that joined with an invite link is approved and hands over its first order, both shops get one commission-free month, starting next month. Rewards from fake accounts or staged orders may be cancelled.</p>
                    <h2 class="h5 mt-4">6. Reviews</h2>
                    <p>Only collected orders can be reviewed. Abusive or misleading reviews may be removed.</p>
                    <h2 class="h5 mt-4">7. Limits of responsibility</h2>
                    <p>SheshBazar runs the service as reliably as it can, but does not guarantee the quality of a shop's items or that the site is always available without interruption.</p>
                    <h2 class="h5 mt-4">8. Changes and contact</h2>
                    <p>These terms may be updated from time to time; important changes are announced on the site. For questions see the <a href="${ctx}/help">help page</a>. How your data is kept is described in the <a href="${ctx}/privacy">privacy policy</a>.</p>
                </c:otherwise>
            </c:choose>
        </article>
    </div>
</t:page>
