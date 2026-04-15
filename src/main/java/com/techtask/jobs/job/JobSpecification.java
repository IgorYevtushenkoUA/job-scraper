package com.techtask.jobs.job;

import org.springframework.data.jpa.domain.Specification;

public class JobSpecification {

    private JobSpecification() {
    }

    public static Specification<Job> build(JobFilter filter) {
        return Specification
                .where(isActive())
                .and(likeTitle(filter.title()))
                .and(likeCompany(filter.company()))
                .and(likeLocation(filter.location()))
                .and(hasFunction(filter.jobFunction()))
                .and(hasIndustry(filter.industry()))
                .and(isRemote(filter.isRemote()))
                .and(hasTag(filter.tag()));
    }

    private static Specification<Job> isActive() {
        return (root, query, cb) -> cb.isTrue(root.get("isActive"));
    }

    private static Specification<Job> likeTitle(String title) {
        return (root, query, cb) -> title == null ? null :
                cb.like(cb.lower(root.get("title")), "%" + title.toLowerCase() + "%");
    }

    private static Specification<Job> likeCompany(String company) {
        return (root, query, cb) -> company == null ? null :
                cb.like(cb.lower(root.get("companyName")), "%" + company.toLowerCase() + "%");
    }

    private static Specification<Job> likeLocation(String location) {
        return (root, query, cb) -> location == null ? null :
                cb.like(cb.lower(root.get("location")), "%" + location.toLowerCase() + "%");
    }

    private static Specification<Job> hasFunction(String jobFunction) {
        return (root, query, cb) -> jobFunction == null ? null :
                cb.like(cb.lower(root.get("jobFunction")), "%" + jobFunction.toLowerCase() + "%");
    }

    private static Specification<Job> hasIndustry(String industry) {
        return (root, query, cb) -> industry == null ? null :
                cb.like(cb.lower(root.get("industry")), "%" + industry.toLowerCase() + "%");
    }

    private static Specification<Job> isRemote(Boolean remote) {
        return (root, query, cb) -> remote == null ? null :
                cb.equal(root.get("isRemote"), remote);
    }

    private static Specification<Job> hasTag(String tag) {
        return (root, query, cb) -> {
            if (tag == null) return null;
            var subquery = query.subquery(Long.class);
            var tagRoot = subquery.from(JobTag.class);
            subquery.select(tagRoot.get("job").get("id"))
                    .where(cb.equal(cb.lower(tagRoot.get("tag")), tag.toLowerCase()));
            return root.get("id").in(subquery);
        };
    }
}
