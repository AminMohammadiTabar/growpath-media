package com.growthpath.controller.admin;

import jakarta.servlet.http.HttpSession;
import com.growthpath.controller.admin.DemoMediaCatalog.Asset;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Hybrid video-management UI. Session metadata is demonstrative; no upload or public publication occurs. */
@Controller
@ConditionalOnProperty(name = "growthpath.admin-media.enabled", havingValue = "false", matchIfMissing = true)
@RequestMapping("/admin/videos")
public class AdminVideosController {
    private static final String KEY = "growthPathVideoDemo";
    private static final Map<String, String> STATES = Map.of("DRAFT", "پیش‌نویس", "PUBLISHED", "منتشر شده", "ARCHIVED", "بایگانی شده");

    /** Renders the list with actual counts of the current demonstration dataset. */
    @GetMapping
    public String list(HttpSession session, Model model) {
        Demo demo = demo(session);
        base(model, "مدیریت بلاگ چندرسانه‌ای");
        model.addAttribute("videoRows", demo.rows.stream().map(AdminVideosController::view).toList());
        model.addAttribute("categories", options(demo.categories, ""));
        return "admin/videos/list";
    }

    /** Opens the shared editor with an empty draft. */
    @GetMapping("/create")
    public String create(HttpSession session, Model model) {
        return editor(demo(session), new Item(0,"","","","","","","","",0,"DRAFT","",0,0,0), false, model);
    }

    /** Resolves the selected record for editing, or returns HTTP 404. */
    @GetMapping("/{id}/edit")
    public String edit(@PathVariable("id") long id, HttpSession session, Model model) {
        Demo demo = demo(session);
        return editor(demo, find(demo,id), true, model);
    }

    /** Renders a private demo preview; only allowlisted static clips can play after saving. */
    @GetMapping("/{id}/preview")
    public String preview(@PathVariable("id") long id, HttpSession session, Model model) {
        base(model, "پیش‌نمایش ویدئو");
        model.addAttribute("item", view(find(demo(session),id)));
        return "admin/videos/preview";
    }

    /** Saves validated session metadata, retaining counters and first publication date. */
    @PostMapping("/save")
    public String save(@RequestParam(name="id",defaultValue="0") long id,
                       @RequestParam("title") String title, @RequestParam("category") String category,
                       @RequestParam("summary") String summary, @RequestParam("body") String body,
                       @RequestParam(name="videoKey",defaultValue="") String videoKey,
                       @RequestParam(name="videoName",defaultValue="") String videoName,
                       @RequestParam(name="coverKey",defaultValue="") String coverKey,
                       @RequestParam(name="coverName",defaultValue="") String coverName,
                       @RequestParam(name="duration",defaultValue="0") int duration,
                       @RequestParam("status") String status, HttpSession session, Model model, RedirectAttributes redirect) {
        Demo demo = demo(session);
        Item old = id == 0 ? null : find(demo,id);
        Asset video = asset(videoKey,true), cover = asset(coverKey,false);
        Item item = new Item(id,title.strip(),category,summary.strip(),body,videoKey,video == null ? videoName : video.name(),
                coverKey,cover == null ? coverName : cover.name(),video == null ? duration : video.seconds(),status,
                old == null ? "" : old.date,old == null ? 0 : old.views,old == null ? 0 : old.likes,old == null ? 0 : old.comments);
        // Metadata from the browser is untrusted. A draft can be incomplete, but publish requires a video selection.
        if (item.title.isBlank() || item.title.length()>200 || !demo.categories.contains(category) || summary.length()>500
                || body.length()>50000 || !List.of("DRAFT","PUBLISHED").contains(status)
                || (!videoKey.isEmpty() && video == null) || (!coverKey.isEmpty() && cover == null)
                || !validName(item.videoName, List.of(".mp4")) || !validName(item.coverName,List.of(".jpg",".jpeg",".png",".webp"))
                || item.duration<0 || item.duration>86400 || (item.videoName.isEmpty() && item.duration!=0)
                || (status.equals("PUBLISHED") && item.videoName.isEmpty())) {
            model.addAttribute("error","عنوان، دسته‌بندی، فایل ویدئو و محدودیت فیلدها را بررسی کنید.");
            return editor(demo,item,id!=0,model);
        }
        long savedId = old == null ? demo.nextId++ : id;
        Item saved = new Item(savedId,item.title,category,item.summary,body,item.videoKey,item.videoName,item.coverKey,item.coverName,item.duration,status,
                publicationDate(item,status),item.views,item.likes,item.comments);
        if (old != null) demo.rows.remove(old);
        demo.rows.add(0,saved);
        redirect.addFlashAttribute("notice","اطلاعات ویدئو در نشست آزمایشی ذخیره شد؛ انتشار عمومی انجام نشده است.");
        return "redirect:/admin/videos";
    }

    /** Applies a confirmed delete, archive or status change without touching shared files. */
    @PostMapping("/{id}/action")
    public String action(@PathVariable("id") long id,@RequestParam("action") String action,
                         @RequestParam(name="status",defaultValue="") String status,HttpSession session,RedirectAttributes redirect) {
        Demo demo = demo(session);
        Item item = find(demo,id);
        if (action.equals("delete")) demo.rows.remove(item);
        else if (action.equals("archive") || (action.equals("status") && STATES.containsKey(status))) {
            String next = action.equals("archive") ? "ARCHIVED" : status;
            if (next.equals("PUBLISHED") && item.videoName.isEmpty()) {
                redirect.addFlashAttribute("notice","برای انتشار آزمایشی ابتدا فایل ویدئو را انتخاب کنید.");
                return "redirect:/admin/videos";
            }
            demo.rows.set(demo.rows.indexOf(item),new Item(id,item.title,item.category,item.summary,item.body,item.videoKey,item.videoName,
                    item.coverKey,item.coverName,item.duration,next,publicationDate(item,next),item.views,item.likes,item.comments));
        } else throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        redirect.addFlashAttribute("notice","عملیات در نشست آزمایشی انجام شد.");
        return "redirect:/admin/videos";
    }

    /** Adds a unique video category to this session only. */
    @PostMapping("/categories")
    public String category(@RequestParam("name") String name,HttpSession session,RedirectAttributes redirect) {
        Demo demo = demo(session);
        String clean = name.strip();
        if (clean.isBlank() || clean.length()>60 || demo.categories.contains(clean))
            redirect.addFlashAttribute("notice","نام دسته‌بندی نامعتبر یا تکراری است.");
        else { demo.categories.add(clean); redirect.addFlashAttribute("notice","دسته‌بندی نمونه اضافه شد."); }
        return "redirect:/admin/videos";
    }

    /** Names are labels only: reject path separators, control characters and unexpected extensions. */
    private static boolean validName(String name,List<String> suffixes) {
        if (name.isEmpty()) return true;
        if (name.length()>255 || name.contains("/") || name.contains("\\") || name.chars().anyMatch(Character::isISOControl)) return false;
        return suffixes.stream().anyMatch(name.toLowerCase(Locale.ROOT)::endsWith);
    }

    /** Resolve an asset by both identifier and expected media type. */
    private static Asset asset(String key,boolean video) {
        return DemoMediaCatalog.find(key,video);
    }

    /** Assemble a view model without exposing arbitrary file paths. */
    private static Map<String,Object> view(Item i) {
        Map<String,Object> row = new LinkedHashMap<>();
        row.put("id",i.id); row.put("title",i.title); row.put("category",i.category); row.put("summary",i.summary); row.put("body",i.body);
        row.put("videoKey",i.videoKey); row.put("videoName",i.videoName); row.put("coverKey",i.coverKey); row.put("coverName",i.coverName);
        Asset v=asset(i.videoKey,true), c=asset(i.coverKey,false);
        row.put("videoUrl",v==null?"":v.url()); row.put("coverUrl",c==null?"":c.url());
        row.put("duration",i.duration); row.put("durationLabel",i.duration<=0?"—":String.format(Locale.ROOT,"%02d:%02d",i.duration/60,i.duration%60));
        row.put("status",i.status); row.put("statusLabel",STATES.getOrDefault(i.status,"")); row.put("date",i.date.isBlank()?"—":i.date);
        row.put("views",i.views); row.put("likes",i.likes); row.put("comments",i.comments);
        return row;
    }

    /** Reuses the same template for create/edit and supplies the typed demo media picker. */
    private static String editor(Demo demo,Item item,boolean editing,Model model) {
        base(model,editing?"ویرایش ویدئو":"ایجاد ویدئوی جدید");
        model.addAttribute("item",view(item)); model.addAttribute("editing",editing);
        model.addAttribute("categories",options(demo.categories,item.category));
        model.addAttribute("library",DemoMediaCatalog.view());
        return "admin/videos/editor";
    }

    /** Shared admin chrome flags keep navigation and resource loading consistent. */
    private static void base(Model model,String heading) {
        model.addAttribute("pageTitle",heading+" | مسیر رشد"); model.addAttribute("heading",heading);
        model.addAttribute("adminName","مدیر سایت"); model.addAttribute("videosActive",true); model.addAttribute("videosPage",true);
    }

    /** Preserve historical first publication date even after archive. */
    private static String publicationDate(Item i,String status) {
        return status.equals("PUBLISHED") && i.date.isBlank()?LocalDate.now().toString():i.date;
    }
    private static List<Map<String,Object>> options(List<String> values,String selected) {
        return values.stream().map(v -> Map.<String,Object>of("value",v,"label",v,"selected",v.equals(selected))).toList();
    }
    private static Item find(Demo demo,long id) {
        return demo.rows.stream().filter(i -> i.id==id).findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
    /** Initialize one isolated dataset per HTTP session. No DMS or database calls occur. */
    private static Demo demo(HttpSession session) {
        synchronized (session) {
            Object existing=session.getAttribute(KEY); if(existing instanceof Demo d) return d;
            Demo d=new Demo(); session.setAttribute(KEY,d); return d;
        }
    }
    /** Demo-only records; intentionally not JPA entities. */
    private record Item(long id,String title,String category,String summary,String body,String videoKey,String videoName,
                        String coverKey,String coverName,int duration,String status,String date,int views,int likes,int comments) {}
    /** Small fictional dataset, with local three-second clips only for playback verification. */
    private static final class Demo {
        final List<String> categories=new ArrayList<>(List.of("فرزندپروری","مطالعه و آموزش","مشاوره کودک","مهارت‌های هیجانی"));
        final List<Item> rows=new ArrayList<>(List.of(
                seed(1,"معرفی مسیرهای رشد فردی در کودکان","فرزندپروری","PUBLISHED","2026-11-27",8450,432,24,"kids"),
                seed(2,"روش‌های افزایش تمرکز در مطالعه","مطالعه و آموزش","PUBLISHED","2026-11-25",2980,217,18,"study"),
                seed(3,"مدیریت احساسات در نوجوانان","مشاوره کودک","PUBLISHED","2026-11-21",5360,319,31,"family"),
                seed(4,"نقش بازی در رشد اجتماعی کودک","فرزندپروری","DRAFT","",0,0,0,"kids"),
                seed(5,"راهکارهای کاهش استرس روزانه","مشاوره کودک","ARCHIVED","2026-11-10",1790,89,6,"family"),
                seed(6,"عادت‌های کوچک مطالعه","مطالعه و آموزش","PUBLISHED","2026-11-08",760,32,5,"study"),
                seed(7,"گفت‌وگو با فرزندان درباره احساسات","مهارت‌های هیجانی","DRAFT","",0,0,0,"family"),
                seed(8,"یادگیری همراه با بازی","فرزندپروری","PUBLISHED","2026-11-01",205,8,2,"kids")));
        long nextId=9;
    }
    private static Item seed(long id,String title,String category,String status,String date,int views,int likes,int comments,String key) {
        Asset v=asset(key+"-video",true),c=asset(key+"-cover",false);
        return new Item(id,title,category,"خلاصه نمونه برای بررسی طراحی.","این پست و کلیپ کوتاه صرفاً نمونه آزمایشی هستند.",v.key(),v.name(),c.key(),c.name(),v.seconds(),status,date,views,likes,comments);
    }
}
